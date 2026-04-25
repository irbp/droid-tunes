package dev.italopaulino.droidtunes.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withNameContaining
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class DataLayerRulesTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `repository interfaces should reside in domain layer`() {
        productionScope
            .interfaces()
            .withNameEndingWith("Repository")
            .assertTrue { it.resideInPackage("..domain..") }
    }

    @Test
    fun `data source interfaces should reside in data layer`() {
        productionScope
            .interfaces()
            .withNameEndingWith("DataSource")
            .assertTrue { it.resideInPackage("..data..") }
    }

    @Test
    fun `Dto classes should reside in data layer`() {
        productionScope
            .classes()
            .withNameEndingWith("Dto")
            .assertTrue { it.resideInPackage("..data..") }
    }

    @Test
    fun `Entity classes should reside in data layer`() {
        productionScope
            .classes()
            .withNameEndingWith("Entity")
            .assertTrue { it.resideInPackage("..data..") }
    }

    @Test
    fun `Dao interfaces should reside in data layer`() {
        productionScope
            .interfaces()
            .withNameEndingWith("Dao")
            .assertTrue { it.resideInPackage("..data..") }
    }

    @Test
    fun `mapper functions should reside in data layer`() {
        productionScope
            .functions()
            .withNameContaining("to")
            .filter { it.hasNameEndingWith("Dto") || it.hasNameEndingWith("Entity") }
            .assertTrue { it.resideInPackage("..data..") }
    }
}
