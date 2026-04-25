package dev.italopaulino.droidtunes.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class PackageStructureTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `feature files should reside in domain data or presentation subpackages`() {
        productionScope
            .files
            .withPackage("dev.italopaulino.droidtunes.feature.*")
            .assertTrue { file ->
                val pkg = file.packagee!!.name
                pkg.contains(".domain.") ||
                    pkg.contains(".data.") ||
                    pkg.contains(".presentation.") ||
                    pkg.endsWith(".domain") ||
                    pkg.endsWith(".data") ||
                    pkg.endsWith(".presentation")
            }
    }

    @Test
    fun `core files should reside in allowed subpackages`() {
        val allowedCoreSubpackages = listOf(
            "domain",
            "data",
            "presentation",
            "designsystem",
            "database",
            "di",
            "network",
        )

        productionScope
            .files
            .withPackage("dev.italopaulino.droidtunes.core.*")
            .assertTrue { file ->
                val subpackage = file.packagee!!
                    .name
                    .removePrefix("dev.italopaulino.droidtunes.core.")
                    .substringBefore(".")
                allowedCoreSubpackages.contains(subpackage)
            }
    }
}
