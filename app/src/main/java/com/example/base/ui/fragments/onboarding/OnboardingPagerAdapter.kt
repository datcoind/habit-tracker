package com.example.base.ui.fragments.onboarding

import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.viewpager2.adapter.FragmentStateAdapter

class OnboardingPagerAdapter(
    listFragment: List<PagerOnboard>,
    fragmentManager: FragmentManager,
    lifecycle: Lifecycle
) : FragmentStateAdapter(fragmentManager, lifecycle) {

    private var pages = listFragment.toList()

    override fun getItemCount(): Int = pages.size

    override fun createFragment(position: Int): Fragment {
        return when (pages[position]) {
            PagerOnboard.ONBOARD_1 -> Onboarding1Fragment()
            PagerOnboard.ONBOARD_2 -> Onboarding2Fragment()
            PagerOnboard.ONBOARD_3 -> Onboarding3Fragment()
            PagerOnboard.ONBOARD_NATIVE_FULL -> OnboardingNativeFragment()
        }
    }

    override fun getItemId(position: Int): Long {
        return pages[position].pageId
    }

    override fun containsItem(itemId: Long): Boolean {
        return pages.any { it.pageId == itemId }
    }

    fun getPageAt(position: Int): PagerOnboard? {
        return pages.getOrNull(position)
    }

    fun getPages(): List<PagerOnboard> = pages.toList()

    fun updatePages(newPages: List<PagerOnboard>) {
        pages = newPages.toList()
        notifyDataSetChanged()
    }
}