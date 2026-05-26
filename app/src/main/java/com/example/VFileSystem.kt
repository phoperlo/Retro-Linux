package com.example

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

sealed class VNode {
    abstract val name: String
    abstract var parent: VDirectory?
    abstract var permissions: String
    abstract val isDirectory: Boolean

    class VFile(
        override val name: String,
        var content: String,
        override var permissions: String = "-rw-r--r--",
        var owner: String = "root",
        var group: String = "root"
    ) : VNode() {
        override var parent: VDirectory? = null
        override val isDirectory: Boolean = false
    }

    class VDirectory(
        override val name: String,
        override var permissions: String = "drwxr-xr-x",
        var owner: String = "root",
        var group: String = "root"
    ) : VNode() {
        override var parent: VDirectory? = null
        override val isDirectory: Boolean = true
        val children = mutableMapOf<String, VNode>()

        fun add(node: VNode) {
            node.parent = this
            children[node.name] = node
        }

        fun remove(name: String): VNode? {
            val node = children.remove(name)
            node?.parent = null
            return node
        }
    }
}

class VFileSystem {
    val root = VNode.VDirectory("/")
    var currentDir: VNode.VDirectory = root

    init {
        setupInitialFiles()
    }

    private fun setupInitialFiles() {
        // Bin directory
        val bin = VNode.VDirectory("bin")
        root.add(bin)
        
        // Add bin binaries (executable files with -rwxr-xr-x)
        val binCommands = listOf("ls", "cat", "chmod", "mkdir", "rm", "cp", "mv", "clear", "whoami", "date", "help", "exit")
        for (cmd in binCommands) {
            bin.add(VNode.VFile(cmd, "[ELF Binary for $cmd]", "rwxr-xr-x"))
        }

        // etc directory
        val etc = VNode.VDirectory("etc")
        root.add(etc)
        etc.add(VNode.VFile("passwd", "root:x:0:0:Linus Torvalds:/usr/root:/bin/sh", "-rw-r--r--"))
        etc.add(VNode.VFile("hostname", "torvalds-386", "-rw-r--r--"))
        etc.add(VNode.VFile("rc", "# /etc/rc - System initialization\nhostname torvalds-386\necho \"System initialization completed successfully.\"\n", "-rwxr-xr-x"))

        // usr directory
        val usr = VNode.VDirectory("usr")
        root.add(usr)
        val usrRoot = VNode.VDirectory("root")
        usr.add(usrRoot)
        
        // Some retro source code files in root directory
        usrRoot.add(VNode.VFile("hello.c", "#include <stdio.h>\n\nint main() {\n    printf(\"Hello from Linux 0.11!\\n\");\n    return 0;\n}\n", "-rw-r--r--"))

        // dev directory
        val dev = VNode.VDirectory("dev")
        root.add(dev)
        dev.add(VNode.VFile("tty0", "[Character Device: tty0]", "crw--w--w-"))
        dev.add(VNode.VFile("hda", "[Block Device: Primary IDE HDD]", "brw-rw----"))

        // README.txt in root
        root.add(VNode.VFile(
            "README.txt",
            "Hello everybody out there using minix -\n" +
            "I’m doing a (free) operating system (just a hobby,\n" +
            "won't be big and professional like gnu) for 386(486) AT clones.\n" +
            "This has been brewing since april, and is starting to get ready.\n" +
            "I'd like any feedback on things people like/dislike in minix,\n" +
            "as my OS resembles it somewhat (same physical layout of the\n" +
            "file-system (due to practical reasons) among other things).\n",
            "-rw-r--r--"
        ))
    }

    /**
     * Resolve path starting from root or current directory
     */
    fun resolvePath(path: String): VNode? {
        if (path.isEmpty()) return currentDir
        
        val segments = path.split("/").filter { it.isNotEmpty() }
        var temp: VNode = if (path.startsWith("/")) root else currentDir

        for (seg in segments) {
            if (temp !is VNode.VDirectory) return null
            when (seg) {
                "." -> { /* Stay here */ }
                ".." -> {
                    temp = temp.parent ?: root
                }
                else -> {
                    val child = temp.children[seg] ?: return null
                    temp = child
                }
            }
        }
        return temp
    }

    /**
     * Get path string from standard directory structure
     */
    fun getAbsolutePath(dir: VNode.VDirectory = currentDir): String {
        if (dir == root) return "/"
        val pathSegments = mutableListOf<String>()
        var temp: VNode.VDirectory? = dir
        while (temp != null && temp != root) {
            pathSegments.add(0, temp.name)
            temp = temp.parent
        }
        return "/" + pathSegments.joinToString("/")
    }

    /**
     * Date for 1991 / 1992
     */
    fun getFormattedDate(): String {
        val calendar = Calendar.getInstance()
        // Lock the year to 1991, but preserve current hour, minute, second, day of week & month for realism!
        val sdf = SimpleDateFormat("EEE MMM dd HH:mm:ss", Locale.US)
        sdf.timeZone = TimeZone.getDefault()
        val dateStr = sdf.format(calendar.time)
        return "$dateStr UTC 1991"
    }
}
