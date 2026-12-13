package com.example.bb

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentTransaction
import com.example.bb.databinding.ActivityMainBinding
import com.example.bb.ui.AiChatFragment
import com.example.bb.ui.BannerKind
import com.example.bb.ui.GoalsFragment
import com.example.bb.ui.HidesBottomBar
import com.example.bb.ui.HomeFragment
import com.example.bb.ui.LoginFragment
import com.example.bb.ui.Navigator
import com.example.bb.ui.NewGoalFragment
import com.example.bb.ui.ProfileFragment
import com.example.bb.ui.TopUpFragment

class MainActivity : AppCompatActivity(), Navigator {

    private var _binding: ActivityMainBinding? = null
    private val binding get() = _binding!!

    private var navWanted = false
    private var keyboardVisible = false

    private val handler = Handler(Looper.getMainLooper())
    private val hideBannerRunnable = Runnable { hideBanner() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        _binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            applyBottomNavVisibility()
            insets
        }

        binding.navHome.setOnClickListener { goHome() }
        binding.navAi.setOnClickListener { selectTab(AiChatFragment()) }
        binding.navGoals.setOnClickListener { selectTab(GoalsFragment()) }
        binding.navProfile.setOnClickListener { selectTab(ProfileFragment()) }

        supportFragmentManager.registerFragmentLifecycleCallbacks(
            object : FragmentManager.FragmentLifecycleCallbacks() {
                override fun onFragmentResumed(fm: FragmentManager, f: Fragment) {
                    if (f.id == binding.fragmentContainer.id) updateBottomNav(f)
                }
            },
            false
        )

        binding.tvBanner.setOnClickListener {
            handler.removeCallbacks(hideBannerRunnable)
            hideBanner()
        }

        if (savedInstanceState == null) {
            val app = application as BBApp
            val userId = app.session.userId
            val loggedIn = userId > 0L && app.repository.getUser(userId) != null
            openRoot(if (loggedIn) HomeFragment() else LoginFragment())
        }
    }

    override fun open(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN)
            .replace(binding.fragmentContainer.id, fragment)
            .addToBackStack(null)
            .commit()
    }

    override fun openRoot(fragment: Fragment) {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
        supportFragmentManager.beginTransaction()
            .setReorderingAllowed(true)
            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
            .replace(binding.fragmentContainer.id, fragment)
            .commit()
    }

    override fun openTab(fragment: Fragment) {
        home()
        open(fragment)
    }

    private fun goHome() {
        val current = supportFragmentManager.findFragmentById(binding.fragmentContainer.id)
        if (current !is HomeFragment) home()
    }

    private fun selectTab(fragment: Fragment) {
        val current = supportFragmentManager.findFragmentById(binding.fragmentContainer.id)
        if (current != null && current::class == fragment::class) return
        openTab(fragment)
    }

    private fun updateBottomNav(current: Fragment) {
        navWanted = current !is HidesBottomBar
        binding.navHome.isSelected = current is HomeFragment
        binding.navAi.isSelected = current is AiChatFragment
        binding.navGoals.isSelected = current is GoalsFragment ||
            current is NewGoalFragment ||
            current is TopUpFragment
        binding.navProfile.isSelected = current is ProfileFragment
        applyBottomNavVisibility()
    }

    private fun applyBottomNavVisibility() {
        _binding?.bottomNav?.isVisible = navWanted && !keyboardVisible
    }

    override fun back() {
        onBackPressedDispatcher.onBackPressed()
    }

    override fun home() {
        supportFragmentManager.popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE)
    }

    override fun openAuthor() {
        startActivity(Intent(this, AuthorActivity::class.java))
    }

    override fun showNotification(message: String, kind: BannerKind) {
        val banner = binding.tvBanner
        handler.removeCallbacks(hideBannerRunnable)
        banner.animate().cancel()
        banner.text = message
        banner.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, kind.colorRes))
        banner.translationY = -OFFSCREEN_PX
        banner.isVisible = true
        banner.doOnPreDraw {
            banner.translationY = -bannerOffset(banner.height)
            banner.animate().translationY(0f).setDuration(250L).start()
        }
        handler.postDelayed(hideBannerRunnable, BANNER_DURATION_MS)
    }

    private fun hideBanner() {
        val banner = _binding?.tvBanner ?: return
        banner.animate()
            .translationY(-bannerOffset(banner.height))
            .setDuration(200L)
            .withEndAction { _binding?.tvBanner?.isVisible = false }
            .start()
    }

    private fun bannerOffset(height: Int): Float =
        height + 2 * resources.getDimension(R.dimen.gap)

    override fun onDestroy() {
        handler.removeCallbacks(hideBannerRunnable)
        super.onDestroy()
        _binding = null
    }

    private companion object {
        const val OFFSCREEN_PX = 2000f
        const val BANNER_DURATION_MS = 3500L
    }
}
