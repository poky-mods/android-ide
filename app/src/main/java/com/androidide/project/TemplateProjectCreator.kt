package com.androidide.project

import com.itsaky.androidide.app.BaseApplication
import com.itsaky.androidide.templates.ITemplateProvider
import com.itsaky.androidide.templates.Parameter
import com.itsaky.androidide.templates.ProjectTemplateRecipeResult
import com.itsaky.androidide.templates.StringParameter
import com.itsaky.androidide.templates.Template
import com.itsaky.androidide.templates.impl.ConstraintVerifier
import com.itsaky.androidide.utils.TemplateRecipeExecutor
import java.io.File

/**
 * Bridge between the Compose project-creation UI and the ported AndroidIDE
 * template engine. Executes the exact reference template recipes.
 */
object TemplateProjectCreator {

    @JvmStatic
    fun templates(): List<Template<*>> = ITemplateProvider.getInstance().getTemplates()

    @JvmStatic
    fun labelOf(param: Parameter<*>): String =
        BaseApplication.getBaseInstance().getString(param.name)

    @JvmStatic
    fun validate(template: Template<*>): String? {
        for (param in template.parameters) {
            if (param is StringParameter) {
                val error = ConstraintVerifier.verify(param.value, param.constraints)
                if (error != null) return error
            }
        }
        return null
    }

    @JvmStatic
    fun applyValues(template: Template<*>, values: Map<Int, Any>) {
        for (param in template.parameters) {
            val value = values[param.name] ?: continue
            @Suppress("UNCHECKED_CAST")
            (param as Parameter<Any>).setValue(value, true)
        }
    }

    @JvmStatic
    fun create(template: Template<*>, values: Map<Int, Any>): File {
        applyValues(template, values)
        validate(template)?.let { throw IllegalArgumentException(it) }
        val result = template.recipe.execute(TemplateRecipeExecutor())
        if (result !is ProjectTemplateRecipeResult) {
            throw IllegalStateException("Template did not produce a project: ${template.templateName}")
        }
        return result.data.projectDir
    }
}
