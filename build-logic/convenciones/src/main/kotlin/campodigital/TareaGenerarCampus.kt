package campodigital

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.nio.file.Files
import javax.inject.Inject

/**
 * Regenera en el build `campus.db` (SQLite con FTS4), `edificios.json` y el
 * informe de auditoría a partir de `Univalle/` (plan 11.1–11.4).
 */
@CacheableTask
abstract class TareaGenerarCampus : DefaultTask() {
    @get:InputDirectory
    @get:Optional
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val origenCampus: DirectoryProperty

    @get:Classpath
    abstract val generador: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @get:Inject
    protected abstract val procesos: ExecOperations

    @get:Inject
    protected abstract val archivos: FileSystemOperations

    @TaskAction
    fun generar() {
        val fuente = origenCampus.orNull?.asFile
        if (fuente == null || !fuente.isDirectory) {
            // Sin fuentes no se debe volver a empaquetar un catálogo de otro build.
            archivos.delete { delete(assets.get().asFile) }
            assets.get().asFile.mkdirs()
            logger.warn("Campus: fuentes ausentes; no se empaqueta catálogo precargado.")
            return
        }
        val provisional = Files.createTempDirectory(temporaryDir.toPath(), "campus").toFile()
        val destinoCampus = provisional.resolve("campus").apply { mkdirs() }
        try {
            procesos.javaexec {
                mainClass.set("com.campusdigital.tools.campus.GenerarCampusKt")
                classpath(generador)
                args(fuente.absolutePath, destinoCampus.absolutePath)
            }
            archivos.sync {
                from(provisional)
                into(assets)
            }
        } finally {
            archivos.delete { delete(provisional) }
        }
    }
}
