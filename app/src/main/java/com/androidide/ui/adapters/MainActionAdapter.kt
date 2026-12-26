package com.androidide.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.androidide.R
import com.androidide.databinding.ItemMainActionBinding

/** Reference AndroidIDE home screen actions. */
data class MainAction(val id: Int, val labelRes: Int, val iconRes: Int)

fun referenceMainActions(): List<MainAction> = listOf(
    MainAction(0, R.string.create_project, R.drawable.ic_add),
    MainAction(1, R.string.msg_open_existing_project, R.drawable.ic_folder),
    MainAction(2, R.string.git_clone_repo, R.drawable.ic_git),
    MainAction(3, R.string.title_terminal, R.drawable.ic_terminal),
    MainAction(7, R.string.menu_sdk_manager, R.drawable.ic_android),
    MainAction(4, R.string.msg_preferences, R.drawable.ic_settings),
    MainAction(5, R.string.btn_donate, R.drawable.ic_heart),
    MainAction(6, R.string.btn_docs, R.drawable.ic_docs)
)

/** XML RecyclerView adapter for the home action cards. */
class MainActionAdapter(private val onAction: (Int) -> Unit) :
    RecyclerView.Adapter<MainActionAdapter.ViewHolder>() {

    private val actions = referenceMainActions()

    override fun getItemCount(): Int = actions.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemMainActionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(actions[position], onAction)
    }

    class ViewHolder(private val binding: ItemMainActionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(action: MainAction, onAction: (Int) -> Unit) {
            binding.actionIcon.setImageResource(action.iconRes)
            binding.actionLabel.setText(action.labelRes)
            binding.root.setOnClickListener { onAction(action.id) }
        }
    }
}
