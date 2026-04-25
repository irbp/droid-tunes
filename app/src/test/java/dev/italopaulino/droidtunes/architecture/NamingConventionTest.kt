package dev.italopaulino.droidtunes.architecture

import com.lemonappdev.konsist.api.KoModifier
import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withAnnotationNamed
import com.lemonappdev.konsist.api.ext.list.withNameContaining
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class NamingConventionTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `ViewModel classes should end with ViewModel`() {
        productionScope
            .classes()
            .filter { it.hasParentWithName("ViewModel") }
            .assertTrue { it.hasNameEndingWith("ViewModel") }
    }

    @Test
    fun `classes ending with ViewModel should extend ViewModel`() {
        productionScope
            .classes()
            .withNameEndingWith("ViewModel")
            .assertTrue { it.hasParentWithName("ViewModel") }
    }

    @Test
    fun `State classes in presentation should be data classes`() {
        productionScope
            .classes()
            .withPackage("..presentation..")
            .withNameEndingWith("State")
            .assertTrue { it.hasModifier(KoModifier.DATA) }
    }

    @Test
    fun `Action interfaces in presentation should be sealed interfaces`() {
        productionScope
            .interfaces()
            .withPackage("..presentation..")
            .withNameEndingWith("Action")
            .assertTrue { it.hasModifier(KoModifier.SEALED) }
    }

    @Test
    fun `Event interfaces in presentation should be sealed interfaces`() {
        productionScope
            .interfaces()
            .withPackage("..presentation..")
            .withNameEndingWith("Event")
            .assertTrue { it.hasModifier(KoModifier.SEALED) }
    }

    @Test
    fun `Root composables should end with Root`() {
        productionScope
            .functions()
            .withPackage("..presentation..")
            .withAnnotationNamed("Composable")
            .withNameContaining("Root")
            .assertTrue { it.hasNameEndingWith("Root") }
    }

    @Test
    fun `Screen composables should end with Screen`() {
        productionScope
            .functions()
            .withPackage("..presentation..")
            .withAnnotationNamed("Composable")
            .withNameContaining("Screen")
            .assertTrue { it.hasNameEndingWith("Screen") }
    }

    @Test
    fun `Dto classes in data should be data classes`() {
        productionScope
            .classes()
            .withPackage("..data..")
            .withNameEndingWith("Dto")
            .assertTrue { it.hasModifier(KoModifier.DATA) }
    }

    @Test
    fun `Entity classes in data should be data classes`() {
        productionScope
            .classes()
            .withPackage("..data..")
            .withNameEndingWith("Entity")
            .assertTrue { it.hasModifier(KoModifier.DATA) }
    }

    @Test
    fun `Repository interfaces should end with Repository`() {
        productionScope
            .interfaces()
            .withPackage("..domain..")
            .withNameContaining("Repository")
            .assertTrue { it.hasNameEndingWith("Repository") }
    }

    @Test
    fun `DataSource interfaces should end with DataSource`() {
        productionScope
            .interfaces()
            .withPackage("..data..")
            .withNameContaining("DataSource")
            .assertTrue { it.hasNameEndingWith("DataSource") }
    }

    @Test
    fun `Data source implementations should not end with Impl`() {
        productionScope
            .classes()
            .withPackage("..data..")
            .withNameEndingWith("DataSource")
            .assertTrue { !it.hasNameEndingWith("Impl") }
    }

    @Test
    fun `Route classes should end with Route`() {
        productionScope
            .classes()
            .withPackage("..presentation..")
            .withAnnotationNamed("Serializable")
            .withNameContaining("Route")
            .assertTrue { it.hasNameEndingWith("Route") }
    }
}
