package com.example.base.ui.activities

import android.os.Bundle
import androidx.navigation.fragment.NavHostFragment
import com.example.base.R
import com.example.base.databinding.ActivityMainBinding
import com.example.base.ui.base.ui.BaseActivity
import com.example.base.ui.navigation.HabitFragmentFactory

class MainActivity : BaseActivity<ActivityMainBinding>() {
    override fun onCreate(savedInstanceState: Bundle?) {
        supportFragmentManager.fragmentFactory = HabitFragmentFactory()
        super.onCreate(savedInstanceState)
    }

    override fun createBinding() = ActivityMainBinding.inflate(layoutInflater)
    override fun handleOnBackPressed() {
        val controller =
            (supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment).navController
        if (!controller.popBackStack()) finish()
    }
}
