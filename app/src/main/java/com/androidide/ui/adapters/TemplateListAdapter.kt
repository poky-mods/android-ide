package com.androidide.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.androidide.databinding.ItemTemplateCardBinding
import com.itsaky.androidide.templates.Template

/** XML grid adapter for the ported AndroidIDE project templates. */
class TemplateListAdapter(private val onSelect: (Template<*>) -> Unit) :
    RecyclerView.Adapter<TemplateListAdapter.ViewHolder>() {

    private val templates = mutableListOf<Template<*>>()

    fun submitTemplates(items: List<Template<*>>) {
        templates.clear()
        templates.addAll(items)
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = templates.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTemplateCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(templates[position], onSelect)
    }

    class ViewHolder(private val binding: ItemTemplateCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(template: Template<*>, onSelect: (Template<*>) -> Unit) {
            binding.templateThumb.setImageResource(template.thumb)
            binding.templateName.setText(template.templateName)
            binding.root.setOnClickListener { onSelect(template) }
        }
    }
}
