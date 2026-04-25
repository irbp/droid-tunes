package dev.italopaulino.droidtunes.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withAnnotationNamed
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class KoinDiRulesTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `Koin module variables should end with Module`() {
        productionScope
            .properties()
            .filter { it.hasType { type -> type.name == "Module" } }
            .assertTrue { it.hasNameEndingWith("Module") }
    }

    @Test
    fun `Screen composables should not call koinViewModel`() {
        productionScope
            .functions()
            .withPackage("..presentation..")
            .withAnnotationNamed("Composable")
            .withNameEndingWith("Screen")
            .assertTrue {
                !it.text.contains("koinViewModel()")
            }
    }

    @Test
    fun `Root composables may call koinViewModel`() {
        // This test verifies that Root composables exist and are annotated with Composable.
        // A stricter variant: Root composables should use koinViewModel for their ViewModel parameter.
        productionScope
            .functions()
            .withPackage("..presentation..")
            .withAnnotationNamed("Composable")
            .withNameEndingWith("Root")
            .assertTrue {
                it.parameters.any { param ->
                    param.type.name.contains("ViewModel")
                }
            }
    }
}
