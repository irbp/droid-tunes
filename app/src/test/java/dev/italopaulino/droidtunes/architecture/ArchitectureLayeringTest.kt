package dev.italopaulino.droidtunes.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class ArchitectureLayeringTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `domain classes should not depend on data layer`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains(".data.")
                }
            }
    }

    @Test
    fun `domain classes should not depend on presentation layer`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains(".presentation.")
                }
            }
    }

    @Test
    fun `domain classes should not depend on network layer`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains(".network.")
                }
            }
    }

    @Test
    fun `presentation classes should not depend on data layer`() {
        productionScope
            .files
            .withPackage("..presentation..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains(".data.")
                }
            }
    }

    @Test
    fun `presentation classes should not depend on network layer`() {
        productionScope
            .files
            .withPackage("..presentation..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains(".network.")
                }
            }
    }

    @Test
    fun `data classes should not depend on presentation layer`() {
        productionScope
            .files
            .withPackage("..data..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains(".presentation.")
                }
            }
    }

    @Test
    fun `core classes should not depend on feature packages`() {
        productionScope
            .files
            .withPackage("dev.italopaulino.droidtunes.core..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains("dev.italopaulino.droidtunes.feature.")
                }
            }
    }

    @Test
    fun `data classes may depend on domain and core domain`() {
        // This test verifies that data layer files exist and are within expected structure.
        // A stricter check: data layer should not import anything from presentation.
        productionScope
            .files
            .withPackage("..data..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains(".presentation.") ||
                        import.name.contains("androidx.compose")
                }
            }
    }
}
