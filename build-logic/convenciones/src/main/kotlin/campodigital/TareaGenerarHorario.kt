package campodigital

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileSystemOperations
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import java.nio.file.Files
import javax.inject.Inject

@CacheableTask
abstract class TareaGenerarHorario : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val jsonSira: RegularFileProperty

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
        val provisional = Files.createTempDirectory(temporaryDir.toPath(), "horarios").toFile()
        try {
            procesos.javaexec {
                mainClass.set("com.campusdigital.tools.horario.GenerarHorarioKt")
                classpath(generador)
                args(jsonSira.get().asFile.absolutePath, provisional.absolutePath)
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
