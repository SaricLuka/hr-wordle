package hr.lukasaric.hrwordle.view

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.view.doOnLayout
import androidx.fragment.app.Fragment
import android.widget.GridLayout
import androidx.lifecycle.lifecycleScope
import hr.lukasaric.hrwordle.R
import hr.lukasaric.hrwordle.controller.CroatianTiles
import hr.lukasaric.hrwordle.controller.GameController
import hr.lukasaric.hrwordle.controller.WordApiController
import hr.lukasaric.hrwordle.controller.WordController
import hr.lukasaric.hrwordle.databinding.FragmentGameBinding
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import androidx.core.content.edit
import org.json.JSONArray

class GameFragment : Fragment() {

    private var _binding: FragmentGameBinding? = null
    private val binding get() = _binding!!

    private val wordController: WordController get() = (activity as MainActivity).wordController
    private val wordApiController: WordApiController get() = (activity as MainActivity).wordApiController

    private lateinit var gameController: GameController
    private var progress = ""
    private val progressWords = mutableListOf<String>()
    private val progressCorrectness: MutableList<List<Int>> = mutableListOf()

    companion object {
        private const val GAME_MODE = "game_mode"

        fun newInstance(integerValue: Int): GameFragment {
            val fragment = GameFragment()
            val args = Bundle()
            args.putInt(GAME_MODE, integerValue)
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGameBinding.inflate(inflater, container, false)

        createViews()
        gameController = GameController(binding.wordleGrid, binding.alphabet)
        val gameMode = arguments?.getInt(GAME_MODE) ?: 0

        //val prefs = context?.getSharedPreferences("daily_prefs", Context.MODE_PRIVATE)
        //prefs?.edit()?.clear()?.apply()

        if (gameMode == 0) loadSaved()

        val hiddenInput = binding.inputText
        hiddenInput.doOnLayout { requestViewFocus(hiddenInput) }
        binding.wordleGrid.setOnClickListener { requestViewFocus(hiddenInput) }

        hiddenInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val input = s.toString()
                val tiles = CroatianTiles.split(input)
                if (tiles.size <= CroatianTiles.COUNT) {
                    gameController.fillGrid(input)
                } else if (input.isNotEmpty()) {
                    val trimmedInput = tiles.take(CroatianTiles.COUNT).joinToString("")
                    hiddenInput.removeTextChangedListener(this)
                    hiddenInput.setText(trimmedInput)
                    hiddenInput.setSelection(trimmedInput.length)
                    hiddenInput.addTextChangedListener(this)
                    gameController.fillGrid(trimmedInput)
                }
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        hiddenInput.setOnEditorActionListener { _, actionId, event ->
            val isEnterPressed = actionId == EditorInfo.IME_ACTION_DONE ||
                    (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)

            if (!isEnterPressed) return@setOnEditorActionListener false

            val input = hiddenInput.text.toString().lowercase()

            if (!CroatianTiles.isComplete(input)) {
                requestViewFocus(hiddenInput)
                return@setOnEditorActionListener false
            }

            lifecycleScope.launch {
                val word = wordController.getWordByRijec(input)
                println("Test")
                println(word)
                if (word == null) {
                    Log.i("GameFragment", "Word not found")
                    requestViewFocus(hiddenInput)
                    return@launch
                }

                try {
                    val response =
                        if (gameMode == 0) wordApiController.getWordOfTheDay(input)
                        else wordApiController.getRandomWord(input)

                    gameController.scoreRow(input, response.wordCorrectness)
                    hiddenInput.setText("")
                    fillProgress(response.wordCorrectness, input.uppercase())
                    Log.i("GameFragment", "Response: $response")
                    if(response.word != null){
                        GameDoneFragment.newInstance(
                            title = if(isVictory(response.wordCorrectness)) getString(R.string.victory) else getString(R.string.lose),
                            message = getString(R.string.game_done_text, response.word.rijec + "\n", response.word.definicija)
                        ).show(parentFragmentManager, "victoryDialog")
                    }
                } catch (e: Exception) {
                    Log.e("GameFragment", "Error loading words", e)
                }

                requestViewFocus(hiddenInput)
            }

            false
        }

        binding.shareBtn.setOnClickListener {
            val rootView = requireActivity().window.decorView.rootView
            val bitmap = getScreenshot(rootView)
            val uri = saveImageToCache(bitmap)
            shareImage(uri)
        }

        binding.hintBtn.setOnClickListener {
            lifecycleScope.launch {
                try {
                    val response =
                        if (gameMode == 0) wordApiController.getWordOfTheDayHint()
                        else wordApiController.getRandomWordHint()
                    binding.hintText.text = response
                } catch (e: Exception) {
                    Log.e("GameFragment", "Error loading hint", e)
                }
            }
        }

        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun createViews() {
        val gridLayout = binding.wordleGrid
        val rows = gridLayout.rowCount
        val cols = CroatianTiles.COUNT
        val themedContext = ContextThemeWrapper(requireContext(), R.style.wordle_tile)

        // Leave space for the keyboard and action row on smaller phones.
        val density = resources.displayMetrics.density
        val config = resources.configuration
        val gap = resources.getDimensionPixelOffset(R.dimen.tile_half_gap)
        val maxWidth = (config.screenWidthDp * density - resources.getDimension(R.dimen.grid_clearance)) / cols
        val maxHeight = ((config.screenHeightDp / 17) * density)
            .coerceAtLeast(resources.getDimension(R.dimen.tile_min_size))
        val tileSize = minOf(resources.getDimension(R.dimen.tile_max_size), maxWidth, maxHeight)
            .toInt() - 2 * gap

        for (i in 0 until rows * cols) {
            val tile = TextView(themedContext).apply {
                layoutParams = GridLayout.LayoutParams().apply {
                    width = tileSize
                    height = tileSize
                    marginEnd = gap
                    marginStart = gap
                    bottomMargin = 2 * gap
                }
            }
            gridLayout.addView(tile)
        }
    }

    private fun requestViewFocus(view: View) {
        view.requestFocus()
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun getScreenshot(view: View): Bitmap {
        val bitmap = createBitmap(view.width, view.height)
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        return bitmap
    }

    private fun saveImageToCache(bitmap: Bitmap): Uri {
        val cachePath = File(requireContext().cacheDir, "images")
        cachePath.mkdirs()
        val file = File(cachePath, "screenshot.png")
        FileOutputStream(file).use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider", file)
    }

    private fun shareImage(uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.share_result)))
    }

    private fun fillProgress(correctness: List<Int>, word : String) {
        for (n in correctness) {
            if (n == 0) progress += "⬜"
            else if (n == 1) progress += "\uD83D\uDFE8"
            else if (n == 2) progress += "\uD83D\uDFE9"
        }
        progress += "\n"
        progressWords.add(word)
        progressCorrectness.add(correctness)
        Log.i("GameFragment", "Progress: $progress")
        if (arguments?.getInt(GAME_MODE) != 0) return
        context?.getSharedPreferences("daily_prefs", Context.MODE_PRIVATE)?.edit() {
            putString("daily_string", progress)
            putString("saved_date", LocalDate.now().toString())
            putString("progress_words", JSONArray(progressWords).toString())
            putString("progress_correctness", JSONArray(progressCorrectness).toString())
        }

        val safeContext = context ?: return

        val intent = Intent(safeContext, HrwordleWidget::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(
                AppWidgetManager.EXTRA_APPWIDGET_IDS,
                AppWidgetManager.getInstance(safeContext)
                    .getAppWidgetIds(ComponentName(safeContext, HrwordleWidget::class.java))
            )
        }
        safeContext.sendBroadcast(intent)
    }

    private fun loadSaved(){
        val prefs = context?.getSharedPreferences("daily_prefs", Context.MODE_PRIVATE)

        val savedDate = prefs?.getString("saved_date", null)
        val progressWordsJson = prefs?.getString("progress_words", null)
        val progressCorrectnessJson = prefs?.getString("progress_correctness", null)
        if (progressWordsJson != null && progressCorrectnessJson != null) {
            val progressWordsTemp = mutableListOf<String>()
            val progressCorrectnessTemp: MutableList<List<Int>> = mutableListOf()

            val progressWordsJsonArray = JSONArray(progressWordsJson)
            for (i in 0 until progressWordsJsonArray.length()) {
                progressWordsTemp.add(progressWordsJsonArray.getString(i))
            }

            val outerArray = JSONArray(progressCorrectnessJson)
            for (i in 0 until outerArray.length()) {
                val innerArray = outerArray.getJSONArray(i)
                val innerList = mutableListOf<Int>()
                for (j in 0 until innerArray.length()) {
                    innerList.add(innerArray.getInt(j))
                }
                progressCorrectnessTemp.add(innerList)
            }

            if(savedDate == LocalDate.now().toString()){
                for (i in progressCorrectnessTemp.indices) {
                    gameController.scoreRow(progressWordsTemp[i], progressCorrectnessTemp[i])
                    fillProgress(progressCorrectnessTemp[i], progressWordsTemp[i].uppercase())
                }
            }
        }
    }

    private fun isVictory(correctness: List<Int> ) : Boolean{
        return !(correctness.contains(0) or (correctness.contains(1)))
    }
}
