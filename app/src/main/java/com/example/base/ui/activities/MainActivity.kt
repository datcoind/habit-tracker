package com.example.base.ui.activities
import androidx.navigation.fragment.NavHostFragment
import com.example.base.R
import com.example.base.databinding.ActivityMainBinding
import com.example.base.ui.base.ui.BaseActivity
class MainActivity : BaseActivity<ActivityMainBinding>() {
    override fun createBinding() = ActivityMainBinding.inflate(layoutInflater)
    override fun handleOnBackPressed() {
        val controller=(supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment).navController
        if(!controller.popBackStack()) finish()
    }
}
