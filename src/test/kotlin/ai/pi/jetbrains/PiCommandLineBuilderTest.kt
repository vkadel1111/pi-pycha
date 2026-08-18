package ai.pi.jetbrains

import ai.pi.jetbrains.session.PiCommandLineBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PiCommandLineBuilderTest {

    @Test
    fun `arguments are parsed like a shell command line`() {
        val spec = build(arguments = """--model fast --system "be brief"""")
        assertEquals(listOf("pi", "--model", "fast", "--system", "be brief"), spec.command)
    }

    @Test
    fun `blank arguments produce a bare command`() {
        assertEquals(listOf("pi"), build(arguments = "   ").command)
    }

    @Test
    fun `working directory falls back to the project root`() {
        assertEquals("/home/dev/proj", build().workingDirectory)
    }

    @Test
    fun `configured working directory wins`() {
        assertEquals("/tmp/work", build(workingDirectory = " /tmp/work ").workingDirectory)
    }

    @Test
    fun `home directory is expanded in the executable and the working directory`() {
        val home = System.getProperty("user.home")
        val spec = build(executable = "~/bin/pi", workingDirectory = "~/code")
        assertEquals("$home/bin/pi", spec.executable)
        assertEquals("$home/code", spec.workingDirectory)
    }

    @Test
    fun `user environment overrides the ide defaults`() {
        val spec = build(
            environment = mapOf("PI_IDE" to "custom", "TOKEN" to "abc"),
            ideEnvironment = mapOf("PI_IDE" to "jetbrains", "PI_IDE_PROJECT_ROOT" to "/home/dev/proj"),
        )
        assertEquals("custom", spec.environment["PI_IDE"])
        assertEquals("abc", spec.environment["TOKEN"])
        assertEquals("/home/dev/proj", spec.environment["PI_IDE_PROJECT_ROOT"])
    }

    @Test
    fun `an empty executable falls back to pi`() {
        assertEquals("pi", build(executable = "  ").executable)
    }

    @Test
    fun `a missing binary is not resolvable`() {
        assertFalse(PiCommandLineBuilder.isExecutableResolvable("/nonexistent/pi-binary"))
        assertFalse(PiCommandLineBuilder.isExecutableResolvable(""))
    }

    private fun build(
        executable: String = "pi",
        arguments: String = "",
        workingDirectory: String = "",
        projectRoot: String? = "/home/dev/proj",
        environment: Map<String, String> = emptyMap(),
        ideEnvironment: Map<String, String> = emptyMap(),
    ) = PiCommandLineBuilder.build(
        executable = executable,
        arguments = arguments,
        workingDirectory = workingDirectory,
        projectRoot = projectRoot,
        environment = environment,
        ideEnvironment = ideEnvironment,
    )
}
