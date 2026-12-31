package eu.codeflash.tools

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/** Lässt nur die Zeilen stehen, die zur Minecraft-Version passen. Zeilennummern bleiben gleich. */
abstract class Preprocess extends DefaultTask {
	@InputDirectory
	abstract DirectoryProperty getSource()

	@OutputDirectory
	abstract DirectoryProperty getOutput()

	@Input
	abstract Property<Integer> getMinecraft()

	@TaskAction
	void run() {
		File from = source.get().asFile
		File to = output.get().asFile
		to.deleteDir()
		from.eachFileRecurse { File f ->
			if (!f.name.endsWith('.java')) return
			File out = new File(to, from.toPath().relativize(f.toPath()).toString())
			out.parentFile.mkdirs()
			out.setText(process(f.name, f.readLines('UTF-8')).join('\n') + '\n', 'UTF-8')
		}
	}

	List<String> process(String name, List<String> lines) {
		// Je Ebene: [gerade aktiv, schon ein Zweig genommen]
		List<boolean[]> stack = []
		List<String> out = []
		lines.eachWithIndex { String line, int i ->
			String t = line.trim()
			if (t.startsWith('//#')) {
				if (t.startsWith('//#if ')) {
					boolean yes = matches(t.substring(6))
					stack.add([yes, yes] as boolean[])
				} else {
					if (stack.empty) throw new GradleException("$name:${i + 1}: $t ohne //#if")
					boolean[] top = stack.last()
					if (t.startsWith('//#elif ')) {
						top[0] = !top[1] && matches(t.substring(8))
						top[1] = top[1] || top[0]
					} else if (t == '//#else') {
						top[0] = !top[1]
						top[1] = true
					} else if (t == '//#endif') {
						stack.removeLast()
					} else {
						throw new GradleException("$name:${i + 1}: unbekannt: $t")
					}
				}
				out.add('')
			} else {
				out.add(stack.every { it[0] } ? line : '')
			}
		}
		if (!stack.empty) throw new GradleException("$name: //#endif fehlt")
		return out
	}

	boolean matches(String condition) {
		int mc = minecraft.get()
		return condition.split('&&').every { String part ->
			def m = part.trim() =~ /^MC\s*(>=|<)\s*(\d+)$/
			if (!m.matches()) throw new GradleException("Bedingung nicht verstanden: $part")
			int n = m.group(2) as int
			return m.group(1) == '>=' ? mc >= n : mc < n
		}
	}
}
