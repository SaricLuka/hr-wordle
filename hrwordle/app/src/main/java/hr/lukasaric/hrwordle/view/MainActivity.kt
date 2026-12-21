package hr.lukasaric.hrwordle.view

import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import hr.lukasaric.hrwordle.utility.ThemeManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import hr.lukasaric.hrwordle.R
import hr.lukasaric.hrwordle.controller.AuthController
import hr.lukasaric.hrwordle.controller.WordApiController
import hr.lukasaric.hrwordle.controller.WordController
import hr.lukasaric.hrwordle.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    lateinit var wordController: WordController
    lateinit var wordApiController: WordApiController
    private lateinit var authController: AuthController
    private var signedIn = false
    private var checkingSession = false
    private var wordsReady = false

    private val login = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != RESULT_OK || result.data == null) {
            updateSession(false)
        } else {
            checkingSession = true
            binding.btnAuth.isEnabled = false
            authController.handleAuthResult(result.data) { success, _ ->
                if (success) checkSession() else updateSession(false)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        wordController = WordController(this)
        wordApiController = WordApiController(this)
        authController = AuthController(this)
        val themes = ThemeManager(this)

        setContentView(binding.root)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN

        enableEdgeToEdge()
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        binding.simpleDrawer.bringToFront()
        val drawerLayout = binding.drawerLayout
        val toolbar = binding.toolbar

        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(false)

        val toggle = ActionBarDrawerToggle(
            this, drawerLayout, toolbar,
            R.string.open_menu, R.string.close_menu
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        themes.applyAppTheme()
        binding.switchTheme.isChecked = themes.appDark
        binding.switchTheme.setText(themes.icon(themes.appDark))
        binding.switchTheme.setOnCheckedChangeListener { _, dark ->
            binding.switchTheme.setText(themes.icon(dark))
            themes.setAppDark(dark)
            HrwordleWidget.refreshAll(this)
        }

        binding.btnAuth.setOnClickListener {
            drawerLayout.closeDrawers()
            if (signedIn) {
                authController.logout()
                updateSession(false)
            } else {
                login.launch(authController.getAuthIntent())
            }
        }

        binding.btnDaily.setOnClickListener { openScreen(GameFragment.newInstance(0)) }
        binding.btnRandom.setOnClickListener { openScreen(GameFragment.newInstance(1)) }
        binding.btnWords.setOnClickListener { openScreen(WordListFragment()) }
        supportFragmentManager.addOnBackStackChangedListener { updateHomeVisibility() }
        updateHomeVisibility()
        loadWords()
    }

    private fun loadWords() {
        lifecycleScope.launch {
            try {
                wordController.loadWords()
            } catch (e: IOException) {
                showLoadError()
                return@launch
            } catch (e: HttpException) {
                showLoadError()
                return@launch
            }
            wordsReady = true
            binding.btnWords.isEnabled = true
            binding.syncStatus.visibility = View.INVISIBLE
            updatePlayButtons()
        }
    }

    private fun showLoadError() {
        AlertDialog.Builder(this)
            .setMessage(R.string.word_server_error)
            .setPositiveButton(R.string.retry) { _, _ -> loadWords() }
            .setNegativeButton(android.R.string.cancel) { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    override fun onResume() {
        super.onResume()
        if (!checkingSession) checkSession()
    }

    private fun checkSession() {
        checkingSession = true
        binding.btnAuth.isEnabled = false
        updatePlayButtons()
        authController.isIdTokenInvalid { invalid -> updateSession(!invalid) }
    }

    private fun updateSession(authenticated: Boolean) {
        if (isFinishing || isDestroyed) return
        checkingSession = false
        signedIn = authenticated
        binding.btnAuth.isEnabled = true
        binding.btnAuth.setText(if (signedIn) R.string.btn_logout else R.string.btn_login)
        val name = if (signedIn) authController.getUserName() else null
        binding.welcomeMsg.text = name?.let { getString(R.string.main_welcome_msg, it) }
        binding.welcomeMsg.visibility = if (name == null) View.INVISIBLE else View.VISIBLE
        updatePlayButtons()
        if (!signedIn && !supportFragmentManager.isStateSaved &&
            supportFragmentManager.findFragmentById(binding.gameFrame.id) is GameFragment) {
            supportFragmentManager.popBackStack()
        }
    }

    private fun updatePlayButtons() {
        val canPlay = wordsReady && signedIn && !checkingSession
        for (button in listOf(binding.btnDaily, binding.btnRandom)) {
            button.isEnabled = canPlay
            button.alpha = if (canPlay) 1f else 0.45f
        }
    }

    private fun updateHomeVisibility() {
        binding.homeContent.visibility =
            if (supportFragmentManager.backStackEntryCount == 0) View.VISIBLE else View.GONE
    }

    private fun openScreen(fragment: Fragment) {
        if (supportFragmentManager.isStateSaved || binding.homeContent.visibility != View.VISIBLE) return
        binding.homeContent.visibility = View.GONE
        supportFragmentManager.beginTransaction()
            .replace(binding.gameFrame.id, fragment)
            .addToBackStack(null)
            .commit()
    }
}
