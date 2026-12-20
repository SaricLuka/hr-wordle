package hr.lukasaric.hrwordle.view

import android.content.Intent
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import hr.lukasaric.hrwordle.R
import hr.lukasaric.hrwordle.controller.AuthController
import hr.lukasaric.hrwordle.controller.WordApiController
import hr.lukasaric.hrwordle.controller.WordController
import hr.lukasaric.hrwordle.databinding.ActivityMainBinding
import androidx.core.content.edit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    lateinit var wordController: WordController
    lateinit var wordApiController: WordApiController
    private lateinit var authController: AuthController
    private val RC_AUTH = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        wordController = WordController(this)
        wordApiController = WordApiController(this)
        authController = AuthController(this)
        val sharedPrefs = getSharedPreferences("settings", MODE_PRIVATE)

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
            R.string.app_name, R.string.app_name
        )
        drawerLayout.addDrawerListener(toggle)
        toggle.syncState()


        val savedMode = sharedPrefs.getInt("dark_mode", AppCompatDelegate.MODE_NIGHT_NO)
        AppCompatDelegate.setDefaultNightMode(savedMode)
        if(savedMode == AppCompatDelegate.MODE_NIGHT_YES){
            binding.switchTheme.isChecked = true
            binding.switchTheme.text = getString(R.string.chip_dark)
        }

        binding.switchTheme.setOnCheckedChangeListener { _, isChecked ->
            val mode = if (isChecked) {
                binding.switchTheme.text = getString(R.string.chip_dark)
                AppCompatDelegate.MODE_NIGHT_YES
            } else {
                binding.switchTheme.text = getString(R.string.chip_light)
                AppCompatDelegate.MODE_NIGHT_NO
            }
            sharedPrefs.edit() { putInt("dark_mode", mode) }
            AppCompatDelegate.setDefaultNightMode(mode)
        }

        binding.btnLogout.setOnClickListener {
            authController.logout()
            authController.isIdTokenInvalid { isInvalid ->
                if (isInvalid) {
                    startActivityForResult(authController.getAuthIntent(), RC_AUTH)
                }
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
            updateUIAfterLoading(binding)
            authController.isIdTokenInvalid { isInvalid ->
                if (isInvalid && !isFinishing && !isDestroyed) {
                    startActivityForResult(authController.getAuthIntent(), RC_AUTH)
                }
            }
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
        binding.welcomeMsg.text = getString(R.string.main_welcome_msg, authController.getUserName())
        if(authController.getUserName() != null){
            binding.welcomeMsg.visibility = View.VISIBLE
        }
        else{
            binding.welcomeMsg.visibility = View.INVISIBLE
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
    private fun updateUIAfterLoading(binding: ActivityMainBinding) {
        binding.btnDaily.isEnabled = true
        binding.btnRandom.isEnabled = true
        binding.btnWords.isEnabled = true
        binding.progressBar.visibility = View.GONE
        binding.barStatus.visibility = View.GONE
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == RC_AUTH) {
            authController.handleAuthResult(data) { success, error ->
                if (success) {
                    Log.d("MainActivity", "Auth successful")
                } else {
                    Log.d("MainActivity", "" + error)
                }
            }
        }
    }
}
