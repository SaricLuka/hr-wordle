package hr.lukasaric.hrwordle.view

import android.content.Intent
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


        wordController.resetDatabase(this)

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

        binding.btnDaily.setOnClickListener {
            playTransition(onEnd = {
                callFragment(0)
            })
        }
        binding.btnRandom.setOnClickListener {
            playTransition(onEnd = {
                callFragment(1)
            })
        }
        supportFragmentManager.addOnBackStackChangedListener {
            if (supportFragmentManager.backStackEntryCount == 0) {
                fadeInView(binding.mainTitle)
                fadeInView(binding.btnDaily)
                fadeInView(binding.btnRandom)
                fadeInView(binding.welcomeMsg)
            }
        }

        wordController.loadWords(onComplete = { updateUIAfterLoading(binding) })

        authController.isIdTokenInvalid { isInvalid ->
            if (isInvalid) {
                startActivityForResult(authController.getAuthIntent(), RC_AUTH)
            }
        }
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

    private fun callFragment(gameMode: Int){
        val fragment = GameFragment.newInstance(gameMode)
        supportFragmentManager.beginTransaction()
            .replace(binding.gameFrame.id, fragment)
            .addToBackStack(null)
            .commit()
    }

    private fun updateUIAfterLoading(binding: ActivityMainBinding) {
        binding.btnDaily.isEnabled = true
        binding.btnRandom.isEnabled = true
        binding.progressBar.visibility = View.INVISIBLE
        binding.barStatus.visibility = View.INVISIBLE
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

    private fun playTransition(onEnd: (() -> Unit)? = null){
        fadeOutView(binding.mainTitle)
        fadeOutView(binding.btnDaily)
        fadeOutView(binding.btnRandom)
        fadeOutView(binding.progressBar)
        fadeOutView(binding.barStatus)
        fadeOutView(binding.welcomeMsg, onEnd = onEnd)
    }

    private fun fadeOutView(
        view: View,
        duration: Long = 500,
        hideCompletely: Boolean = true,
        onEnd: (() -> Unit)? = null
    ) {
        view.animate()
            .alpha(0f)
            .setDuration(duration)
            .withEndAction {
                if (hideCompletely) {
                    view.visibility = View.GONE
                }
                onEnd?.invoke()
            }
            .start()
    }

    private fun fadeInView(
        view: View,
        duration: Long = 500
    ) {
        view.alpha = 0f
        view.visibility = View.VISIBLE
        view.animate()
            .alpha(1f)
            .setDuration(duration)
            .start()
    }

}