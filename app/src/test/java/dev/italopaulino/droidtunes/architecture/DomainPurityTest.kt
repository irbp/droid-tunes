package dev.italopaulino.droidtunes.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

class DomainPurityTest {
    private val productionScope = Konsist.scopeFromProduction()

    @Test
    fun `domain classes should not import Android framework`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.startsWith("android.") ||
                        import.name.startsWith("androidx.")
                }
            }
    }

    @Test
    fun `domain classes should not import Java SQL or Javax packages`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.startsWith("java.sql.") ||
                        import.name.startsWith("javax.")
                }
            }
    }

    @Test
    fun `domain classes should not import Compose`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.contains("androidx.compose")
                }
            }
    }

    @Test
    fun `domain classes should not import network libraries`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.startsWith("io.ktor.") ||
                        import.name.startsWith("retrofit2.")
                }
            }
    }

    @Test
    fun `domain classes should not import Room`() {
        productionScope
            .files
            .withPackage("..domain..")
            .assertTrue {
                it.imports.none { import ->
                    import.name.startsWith("androidx.room.")
                }
            }
    }
}
