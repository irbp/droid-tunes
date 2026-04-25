package dev.italopaulino.droidtunes.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class FeatureIndependenceTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `feature packages should not depend on other feature packages`() {
        val featureFiles = productionScope
            .files
            .withPackage("dev.italopaulino.droidtunes.feature.*")

        featureFiles.assertTrue { file ->
            val featureName = file.packagee!!
                .name
                .removePrefix("dev.italopaulino.droidtunes.feature.")
                .substringBefore(".")

            file.imports.none { import ->
                import.name.contains("dev.italopaulino.droidtunes.feature.") &&
                    !import.name.contains("dev.italopaulino.droidtunes.feature.$featureName.")
            }
        }
    }
}
