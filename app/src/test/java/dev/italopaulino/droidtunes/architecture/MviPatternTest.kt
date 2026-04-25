package dev.italopaulino.droidtunes.architecture

import com.lemonappdev.konsist.api.KoModifier
import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withAnnotationNamed
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class MviPatternTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `State classes should be data classes`() {
        productionScope
            .classes()
            .withPackage("..presentation..")
            .withNameEndingWith("State")
            .assertTrue {
                it.hasModifier(KoModifier.DATA)
            }
    }

    @Test
    fun `Action types should be sealed interfaces`() {
        productionScope
            .interfaces()
            .withPackage("..presentation..")
            .withNameEndingWith("Action")
            .assertTrue {
                it.hasModifier(KoModifier.SEALED)
            }
    }

    @Test
    fun `Event types should be sealed interfaces`() {
        productionScope
            .interfaces()
            .withPackage("..presentation..")
            .withNameEndingWith("Event")
            .assertTrue {
                it.hasModifier(KoModifier.SEALED)
            }
    }

    @Test
    fun `Root composables should not pass ViewModel down the tree`() {
        // Screen composables (functions ending with Screen) should not have ViewModel parameter.
        productionScope
            .functions()
            .withPackage("..presentation..")
            .withAnnotationNamed("Composable")
            .withNameEndingWith("Screen")
            .assertTrue {
                it.parameters.none { param ->
                    param.type.name.contains("ViewModel")
                }
            }
    }

    @Test
    fun `Screen composables should have a preview`() {
        productionScope
            .functions()
            .withPackage("..presentation..")
            .withAnnotationNamed("Composable")
            .withNameEndingWith("Screen")
            .assertTrue { screenFunction ->
                productionScope
                    .functions()
                    .withAnnotationNamed("Preview")
                    .any { previewFunction ->
                        previewFunction.text.contains(screenFunction.name)
                    }
            }
    }
}
