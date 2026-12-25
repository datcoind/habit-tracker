package com.example.base.ui.fragments.language

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.base.data.models.LanguageModel
import com.example.base.databinding.ItemLanguageBinding
import com.example.base.ui.base.extension.invisibleView
import com.example.base.ui.base.extension.visibleView


class LanguageAdapter(
    private val isLanguageDup: Boolean = false,
    private val isLanguageSetting: Boolean = false,
    private val onClickItemLanguage: (LanguageModel, Int) -> Unit
) : ListAdapter<LanguageModel, LanguageAdapter.LanguageVH>(DiffCallback()) {

    inner class LanguageVH(
        val binding: ItemLanguageBinding
    ) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): LanguageVH {
        return LanguageVH(
            ItemLanguageBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
        )
    }

    override fun onBindViewHolder(
        holder: LanguageVH,
        position: Int
    ) {
        val item = getItem(position)

        with(holder.binding) {

            ivLanguage.setImageResource(item.image)

            tvLanguage.text = item.languageName

            rlLanguage.isSelected = item.isSelected
            ivCheck.isSelected = item.isSelected

            if (isLanguageSetting || isLanguageDup) {
                lavHand.invisibleView()
            } else {
                if (position == 2) {
                    lavHand.visibleView()
                } else {
                    lavHand.invisibleView()
                }
            }

            clRoot.setOnClickListener {
                onClickItemLanguage(item, position)
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<LanguageModel>() {

        override fun areItemsTheSame(
            oldItem: LanguageModel,
            newItem: LanguageModel
        ): Boolean {
            return oldItem.isoLanguage == newItem.isoLanguage &&
                    oldItem.countryLanguage == newItem.countryLanguage
        }

        override fun areContentsTheSame(
            oldItem: LanguageModel,
            newItem: LanguageModel
        ): Boolean {
            return oldItem == newItem
        }
    }
}