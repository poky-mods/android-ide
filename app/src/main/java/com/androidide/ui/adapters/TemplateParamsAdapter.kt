package com.androidide.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.recyclerview.widget.RecyclerView
import com.androidide.databinding.ItemParamBooleanBinding
import com.androidide.databinding.ItemParamEnumBinding
import com.androidide.databinding.ItemParamStringBinding
import com.itsaky.androidide.templates.EnumParameter
import com.itsaky.androidide.templates.Parameter

/** XML form adapter that renders a template's parameters into editable views. */
class TemplateParamsAdapter(
    parameters: Collection<Parameter<*>>,
    private val values: MutableMap<Int, Any>
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val parameters: List<Parameter<*>> = parameters.toList()

    var enabled: Boolean = true
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    fun snapshot(): Map<Int, Any> = values.toMap()

    override fun getItemViewType(position: Int): Int = when (parameters[position]) {
        is EnumParameter<*> -> TYPE_ENUM
        is com.itsaky.androidide.templates.BooleanParameter -> TYPE_BOOLEAN
        else -> TYPE_STRING
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_BOOLEAN -> BooleanHolder(ItemParamBooleanBinding.inflate(inflater, parent, false))
            TYPE_ENUM -> EnumHolder(ItemParamEnumBinding.inflate(inflater, parent, false))
            else -> StringHolder(ItemParamStringBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val param = parameters[position]
        when (holder) {
            is BooleanHolder -> holder.bind(param, values[param.name] as? Boolean, enabled) {
                commit(param, it)
            }
            is EnumHolder -> holder.bind(param, values[param.name], enabled) {
                commit(param, it)
            }
            is StringHolder -> holder.bind(param, values[param.name]?.toString(), enabled) {
                commit(param, it)
            }
        }
    }

    override fun getItemCount(): Int = parameters.size

    @Suppress("UNCHECKED_CAST")
    private fun commit(param: Parameter<*>, value: Any) {
        values[param.name] = value
        (param as Parameter<Any>).setValue(value)
    }

    private class StringHolder(private val binding: ItemParamStringBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private var bound = false

        init {
            binding.paramStringInput.addTextChangedListener(
                object : android.text.TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) = Unit
                    override fun afterTextChanged(s: android.text.Editable?) {
                        if (bound) onTextChange?.invoke(s?.toString() ?: "")
                        binding.paramStringLayout.error = null
                    }
                }
            )
        }

        var onTextChange: ((String) -> Unit)? = null

        fun bind(
            param: Parameter<*>,
            current: String?,
            enabled: Boolean,
            onValue: (String) -> Unit
        ) {
            val context = binding.root.context
            this.onTextChange = onValue
            val text = current ?: param.value?.toString() ?: ""
            bound = false
            if (binding.paramStringInput.text?.toString() != text) {
                binding.paramStringInput.setText(text)
            }
            binding.paramStringInput.setSelection(binding.paramStringInput.text?.length ?: 0)
            bound = true
            binding.paramStringLayout.hint = context.getString(param.name)
            binding.paramStringLayout.helperText = param.description?.let(context::getString)
            binding.paramStringLayout.error = null
            binding.paramStringInput.isEnabled = enabled
        }
    }

    private class BooleanHolder(private val binding: ItemParamBooleanBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(
            param: Parameter<*>,
            current: Boolean?,
            enabled: Boolean,
            onValue: (Boolean) -> Unit
        ) {
            binding.paramBooleanLabel.setText(param.name)
            val description = param.description
            binding.paramBooleanDescription.visibility =
                if (description == null) android.view.View.GONE else android.view.View.VISIBLE
            if (description != null) {
                binding.paramBooleanDescription.setText(description)
            }
            binding.paramBooleanSwitch.setOnCheckedChangeListener(null)
            val checked = current ?: (param.value as? Boolean ?: false)
            if (binding.paramBooleanSwitch.isChecked != checked) {
                binding.paramBooleanSwitch.isChecked = checked
            }
            binding.paramBooleanSwitch.isEnabled = enabled
            binding.paramBooleanSwitch.setOnCheckedChangeListener { _, value -> onValue(value) }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private class EnumHolder(private val binding: ItemParamEnumBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(
            param: Parameter<*>,
            current: Any?,
            enabled: Boolean,
            onValue: (Any) -> Unit
        ) {
            val context = binding.root.context
            val enumParam = param as? EnumParameter<*>
            val constants = param.value?.javaClass?.enumConstants?.toList().orEmpty()
            val display = enumParam?.displayName as? ((Any) -> String)?
            val labels = constants.map { display?.invoke(it) ?: it.toString() }

            binding.paramEnumLayout.hint = context.getString(param.name)
            binding.paramEnumLayout.helperText = param.description?.let(context::getString)
            if (binding.paramEnumInput.adapter == null) {
                binding.paramEnumInput.setAdapter(
                    ArrayAdapter(context, android.R.layout.simple_list_item_1, labels)
                )
            }
            val selected = current ?: param.value
            val selectedIndex = constants.indexOfFirst { it == selected }
                .let { if (it >= 0) it else 0 }
            val selectedLabel = labels.getOrNull(selectedIndex) ?: ""
            if (binding.paramEnumInput.text?.toString() != selectedLabel) {
                binding.paramEnumInput.setText(selectedLabel, false)
            }
            binding.paramEnumInput.isEnabled = enabled
            binding.paramEnumInput.setOnItemClickListener { _, _, position, _ ->
                val chosen = constants.getOrNull(position)
                if (chosen != null) onValue(chosen)
            }
            binding.paramEnumInput.setOnClickListener {
                if (enabled) binding.paramEnumInput.showDropDown()
            }
        }
    }

    private companion object {
        const val TYPE_STRING = 0
        const val TYPE_BOOLEAN = 1
        const val TYPE_ENUM = 2
    }
}
