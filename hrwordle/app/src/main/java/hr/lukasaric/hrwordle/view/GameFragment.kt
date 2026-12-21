package hr.lukasaric.hrwordle.view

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
import hr.lukasaric.hrwordle.model.GamePreferences
import kotlinx.coroutines.CancellationException

class GameFragment : Fragment() {

    private var _binding: FragmentGameBinding? = null
    private val binding get() = _binding!!

    private val wordController: WordController get() = (activity as MainActivity).wordController
    private val wordApiController: WordApiController get() = (activity as MainActivity).wordApiController

    private lateinit var gameController: GameController
    private lateinit var board: GameBoard

    companion object {
        private const val GAME_MODE = "game_mode"
        private const val HINT_USED = "hint_used"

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
        board = GameBoard(binding.wordleGrid, binding.alphabet)
        val daily = (arguments?.getInt(GAME_MODE) ?: 0) == 0
        gameController = GameController(
            daily, GamePreferences(requireContext()), wordController, wordApiController,
            binding.wordleGrid.rowCount
        )
        gameController.rows.forEach(board::scoreRow)
        gameController.restoreRandomHint(savedInstanceState?.getBoolean(HINT_USED) == true)
        binding.hintBtn.isSelected = gameController.hintUsed

        val hiddenInput = binding.inputText
        hiddenInput.doOnLayout { requestViewFocus(hiddenInput) }
        binding.wordleGrid.setOnClickListener { requestViewFocus(hiddenInput) }

        hiddenInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val input = s.toString()
                val tiles = CroatianTiles.split(input)
                if (tiles.size <= CroatianTiles.COUNT) {
                    board.fillGrid(input)
                } else if (input.isNotEmpty()) {
                    val trimmedInput = tiles.take(CroatianTiles.COUNT).joinToString("")
                    hiddenInput.removeTextChangedListener(this)
                    hiddenInput.setText(trimmedInput)
                    hiddenInput.setSelection(trimmedInput.length)
                    hiddenInput.addTextChangedListener(this)
                    board.fillGrid(trimmedInput)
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

            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val response = gameController.submit(input) ?: return@launch
                    board.scoreRow(gameController.rows.last())
                    hiddenInput.text.clear()
                    if (daily) HrwordleWidget.refreshAll(requireContext())
                    response.word?.let { word ->
                        val title = if (GameController.isVictory(response.wordCorrectness)) {
                            R.string.victory
                        } else R.string.lose
                        MessageDialogFragment.newInstance(
                            getString(title),
                            getString(R.string.game_done_text, word.rijec, word.definicija)
                        ).show(parentFragmentManager, "victoryDialog")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("GameFragment", "Error loading words", e)
                } finally {
                    if (_binding != null) requestViewFocus(hiddenInput)
                }
            }

            false
        }

        binding.shareBtn.setOnClickListener {
            val rootView = requireActivity().window.decorView.rootView
            val bitmap = getScreenshot(rootView)
            val uri = saveImageToCache(bitmap)
            shareImage(uri)
        }

        binding.hintBtn.setOnClickListener { button ->
            button.isEnabled = false
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val response = gameController.hint()
                    if (!childFragmentManager.isStateSaved) {
                        MessageDialogFragment.newInstance(getString(R.string.hint), response)
                            .apply { isCancelable = false }
                            .show(childFragmentManager, "hintDialog")
                        gameController.markHintUsed()
                        button.isSelected = true
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e("GameFragment", "Error loading hint", e)
                } finally {
                    button.isEnabled = true
                }
            }
        }

        return binding.root
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(HINT_USED, gameController.hintUsed)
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
}
