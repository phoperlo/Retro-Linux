package com.example

import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.concurrent.thread

enum class TerminalTheme(val label: String, val textColor: Long, val glowColor: Long) {
    GREEN("Classic Green Phosphor", 0xFF33FF33, 0xFF116611),
    WHITE("Crisp Paper White", 0xFFEEEEEE, 0xFF444444),
    AMBER("Warm Amber Glow", 0xFFFFB000, 0xFF663300)
}

data class TerminalLine(val text: String, val type: LineType = LineType.OUTPUT)

enum class LineType {
    BOOT,
    INPUT,
    OUTPUT,
    ERROR
}

class RetroLinuxViewModel : ViewModel() {

    private val fs = VFileSystem()
    
    // Command input state
    val commandInput = MutableStateFlow("")

    // Screen output lines
    private val _terminalLines = MutableStateFlow<List<TerminalLine>>(emptyList())
    val terminalLines: StateFlow<List<TerminalLine>> = _terminalLines.asStateFlow()

    // Current working directory path string (e.g., "/etc")
    private val _currentPath = MutableStateFlow("/")
    val currentPath: StateFlow<String> = _currentPath.asStateFlow()

    // Screen boot state
    private val _isBooting = MutableStateFlow(true)
    val isBooting: StateFlow<Boolean> = _isBooting.asStateFlow()

    // Selected terminal color theme
    private val _terminalTheme = MutableStateFlow(TerminalTheme.GREEN)
    val terminalTheme: StateFlow<TerminalTheme> = _terminalTheme.asStateFlow()

    // CRT screen distortion scanline toggle
    private val _scanlinesEnabled = MutableStateFlow(true)
    val scanlinesEnabled: StateFlow<Boolean> = _scanlinesEnabled.asStateFlow()

    // Keypress sound effects toggle
    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    // Cursor visibility state for blinking cursor
    private val _cursorVisible = MutableStateFlow(true)
    val cursorVisible: StateFlow<Boolean> = _cursorVisible.asStateFlow()

    private var cursorBlinkJob: Job? = null

    init {
        runBootSequence()
        startCursorBlink()
    }

    fun toggleTheme() {
        val nextIndex = (TerminalTheme.values().indexOf(_terminalTheme.value) + 1) % TerminalTheme.values().size
        _terminalTheme.value = TerminalTheme.values()[nextIndex]
        playBeep(880, 50)
    }

    fun toggleScanlines() {
        _scanlinesEnabled.value = !_scanlinesEnabled.value
        playBeep(1200, 30)
    }

    fun toggleSound() {
        _soundEnabled.value = !_soundEnabled.value
        if (_soundEnabled.value) {
            playBeep(1000, 80)
        }
    }

    private fun startCursorBlink() {
        cursorBlinkJob?.cancel()
        cursorBlinkJob = viewModelScope.launch {
            while (true) {
                delay(550)
                _cursorVisible.value = !_cursorVisible.value
            }
        }
    }

    fun runBootSequence() {
        viewModelScope.launch {
            _isBooting.value = true
            _terminalLines.value = emptyList()
            
            appendBootLine("Loading..................................")
            delay(600)
            
            appendBootLine("Memory: 16384k/16384k available")
            delay(150)
            appendBootLine("Backing store: None")
            delay(150)
            appendBootLine("Partition table: hda1 hda2")
            delay(250)
            appendBootLine("Mounting root file system...")
            delay(400)
            
            appendBootLine("Welcome to Linux 0.11 / MCPE Interim Historical Shell.")
            appendBootLine("Type 'help' for available commands.")
            appendBootLine("")
            
            _isBooting.value = false
            _currentPath.value = fs.getAbsolutePath()
            _terminalLines.value = _terminalLines.value + TerminalLine("/# ", LineType.INPUT)
            
            playBeep(440, 150)
            delay(50)
            playBeep(600, 200)
        }
    }

    private fun appendBootLine(text: String) {
        _terminalLines.value = _terminalLines.value + TerminalLine(text, LineType.BOOT)
        playClickSound(300)
    }

    fun onCommandChange(newValue: String) {
        commandInput.value = newValue
    }

    fun executeCurrentCommand() {
        val rawCmd = commandInput.value
        commandInput.value = ""
        
        // Remove focus request / input state and append executed line to terminal
        val lines = _terminalLines.value.toMutableList()
        if (lines.isNotEmpty() && lines.last().type == LineType.INPUT) {
            lines.removeAt(lines.size - 1)
        }
        
        val currentPromptPrefix = "${if (_currentPath.value == "/") "" else _currentPath.value}/# "
        lines.add(TerminalLine("$currentPromptPrefix$rawCmd", LineType.INPUT))
        _terminalLines.value = lines

        playBeep(600, 10) // Key press click sound
        
        val trimmed = rawCmd.trim()
        if (trimmed.isNotEmpty()) {
            val parts = trimmed.split(Regex("\\s+"))
            val commandName = parts[0]
            val args = parts.drop(1)
            
            processCommand(commandName, args)
        } else {
            // Empty command means just return prompt
            _terminalLines.value = _terminalLines.value + TerminalLine("/# ", LineType.INPUT)
        }
    }

    private fun processCommand(cmd: String, args: List<String>) {
        val outputLines = mutableListOf<TerminalLine>()
        
        when (cmd) {
            "help" -> {
                outputLines.add(TerminalLine("=== RETRO LINUX v0.11 ==="))
                outputLines.add(TerminalLine("Linux 0.11 was released by Linus Torvalds in Dec 1991."))
                outputLines.add(TerminalLine("It was created as a hobby project for 386 AT clones,"))
                outputLines.add(TerminalLine("originally named 'Freax'. Ari Lemke renamed it to Linux."))
                outputLines.add(TerminalLine(""))
                outputLines.add(TerminalLine("Supported command set:"))
                outputLines.add(TerminalLine("  ls [-l | -a]   Get directory list (long or all)"))
                outputLines.add(TerminalLine("  cd [path]      Change active folder directory"))
                outputLines.add(TerminalLine("  cat [file]     Display raw file text information"))
                outputLines.add(TerminalLine("  mkdir [name]   Create directory directory folder"))
                outputLines.add(TerminalLine("  rm [-r] [path] Remove file or directory contents"))
                outputLines.add(TerminalLine("  cp [src] [dst] Copy targeted file storage contents"))
                outputLines.add(TerminalLine("  mv [src] [dst] Move/rename storage item"))
                outputLines.add(TerminalLine("  chmod [p] [f]  Update file permissions list"))
                outputLines.add(TerminalLine("  whoami         Show current terminal prompt user"))
                outputLines.add(TerminalLine("  date           Get system timestamp"))
                outputLines.add(TerminalLine("  freax          Display command on systems renaming"))
                outputLines.add(TerminalLine("  clear          Reset terminal screen visual logger"))
                outputLines.add(TerminalLine("  exit           Reboot system and load kernel"))
            }
            "clear" -> {
                _terminalLines.value = emptyList()
                _terminalLines.value = _terminalLines.value + TerminalLine("/# ", LineType.INPUT)
                return
            }
            "whoami" -> {
                outputLines.add(TerminalLine("root"))
            }
            "date" -> {
                outputLines.add(TerminalLine(fs.getFormattedDate()))
            }
            "freax" -> {
                outputLines.add(TerminalLine("Error: System renamed to LINUX by Ari Lemke in September 1991.", LineType.ERROR))
            }
            "ls" -> {
                var showHidden = false
                var longFormat = false
                val pathArgs = mutableListOf<String>()

                for (arg in args) {
                    if (arg.startsWith("-")) {
                        if (arg.contains("a")) showHidden = true
                        if (arg.contains("l")) longFormat = true
                    } else {
                        pathArgs.add(arg)
                    }
                }

                val targetPath = pathArgs.firstOrNull() ?: ""
                val targetNode = if (targetPath.isEmpty()) fs.currentDir else fs.resolvePath(targetPath)

                if (targetNode == null) {
                    outputLines.add(TerminalLine("ls: cannot access '$targetPath': No such file or directory", LineType.ERROR))
                } else if (!targetNode.isDirectory) {
                    // It's a file, list just this file
                    val file = targetNode as VNode.VFile
                    if (longFormat) {
                        outputLines.add(TerminalLine("${file.permissions}  ${file.owner}  ${file.group}  ${file.content.length} B  ${file.name}"))
                    } else {
                        outputLines.add(TerminalLine(file.name))
                    }
                } else {
                    val dir = targetNode as VNode.VDirectory
                    
                    // Prepare directory items
                    val items = mutableListOf<Pair<String, VNode>>()
                    if (showHidden) {
                        items.add("." to dir)
                        items.add(".." to (dir.parent ?: dir))
                    }
                    items.addAll(dir.children.entries.map { it.key to it.value }.sortedBy { it.first })

                    for ((displayName, node) in items) {
                        if (longFormat) {
                            val sizeStr = if (node is VNode.VFile) "${node.content.length} B" else "1024 B"
                            val owner = if (node is VNode.VFile) node.owner else (node as VNode.VDirectory).owner
                            val group = if (node is VNode.VFile) node.group else (node as VNode.VDirectory).group
                            outputLines.add(TerminalLine("${node.permissions}  $owner  $group  $sizeStr  $displayName"))
                        } else {
                            outputLines.add(TerminalLine(displayName))
                        }
                    }
                }
            }
            "cd" -> {
                val path = args.firstOrNull() ?: "/usr/root"
                val node = fs.resolvePath(path)
                if (node == null) {
                    outputLines.add(TerminalLine("cd: $path: No such file or directory", LineType.ERROR))
                } else if (!node.isDirectory) {
                    outputLines.add(TerminalLine("cd: $path: Not a directory", LineType.ERROR))
                } else {
                    fs.currentDir = node as VNode.VDirectory
                    _currentPath.value = fs.getAbsolutePath()
                }
            }
            "cat" -> {
                val file = args.firstOrNull() ?: ""
                if (file.isEmpty()) {
                    outputLines.add(TerminalLine("cat: missing filename", LineType.ERROR))
                } else {
                    val node = fs.resolvePath(file)
                    if (node == null) {
                        outputLines.add(TerminalLine("cat: $file: No such file or directory", LineType.ERROR))
                    } else if (node.isDirectory) {
                        outputLines.add(TerminalLine("cat: $file: Is a directory", LineType.ERROR))
                    } else {
                        val vfile = node as VNode.VFile
                        val textLines = vfile.content.split("\n")
                        for (tl in textLines) {
                            outputLines.add(TerminalLine(tl))
                        }
                    }
                }
            }
            "mkdir" -> {
                val name = args.firstOrNull() ?: ""
                if (name.isEmpty()) {
                    outputLines.add(TerminalLine("mkdir: missing operand", LineType.ERROR))
                } else {
                    // Simple folder creation in current dir or specific path
                    val lastSlash = name.lastIndexOf('/')
                    val parentPath = if (lastSlash != -1) name.substring(0, lastSlash) else ""
                    val newDirName = if (lastSlash != -1) name.substring(lastSlash + 1) else name

                    val parentNode = if (parentPath.isEmpty()) fs.currentDir else fs.resolvePath(parentPath)
                    if (parentNode == null || !parentNode.isDirectory) {
                        outputLines.add(TerminalLine("mkdir: cannot create directory '$name': Parent directory does not exist", LineType.ERROR))
                    } else {
                        val parentDir = parentNode as VNode.VDirectory
                        if (parentDir.children.containsKey(newDirName)) {
                            outputLines.add(TerminalLine("mkdir: cannot create directory '$name': File exists", LineType.ERROR))
                        } else {
                            val newDir = VNode.VDirectory(newDirName)
                            parentDir.add(newDir)
                            outputLines.add(TerminalLine("mkdir: successfully created directory '$name'"))
                        }
                    }
                }
            }
            "rm" -> {
                var recursive = false
                val targets = mutableListOf<String>()
                for (arg in args) {
                    if (arg == "-r" || arg == "-rf") {
                        recursive = true
                    } else {
                        targets.add(arg)
                    }
                }

                val targetPath = targets.firstOrNull() ?: ""
                if (targetPath.isEmpty()) {
                    outputLines.add(TerminalLine("rm: missing operand", LineType.ERROR))
                } else {
                    val node = fs.resolvePath(targetPath)
                    if (node == null) {
                        outputLines.add(TerminalLine("rm: cannot remove '$targetPath': No such file or directory", LineType.ERROR))
                    } else if (node == fs.root) {
                        outputLines.add(TerminalLine("rm: cannot remove root directory '/'!", LineType.ERROR))
                    } else {
                        if (node.isDirectory && !recursive) {
                            outputLines.add(TerminalLine("rm: cannot remove '$targetPath': Is a directory (use 'rm -r' to remove directory)", LineType.ERROR))
                        } else {
                            val parent = node.parent
                            if (parent != null) {
                                parent.remove(node.name)
                                outputLines.add(TerminalLine("rm: removed '$targetPath'"))
                                // If deleted folder contained our current working directory, fallback to root
                                if (isCurrentDirPathDeleted(node)) {
                                    fs.currentDir = fs.root
                                    _currentPath.value = fs.getAbsolutePath()
                                }
                            } else {
                                outputLines.add(TerminalLine("rm: error removing directory", LineType.ERROR))
                            }
                        }
                    }
                }
            }
            "cp" -> {
                if (args.size < 2) {
                    outputLines.add(TerminalLine("cp: missing file operand", LineType.ERROR))
                } else {
                    val srcPath = args[0]
                    val destPath = args[1]
                    val srcNode = fs.resolvePath(srcPath)
                    
                    if (srcNode == null) {
                        outputLines.add(TerminalLine("cp: cannot stat '$srcPath': No such file or directory", LineType.ERROR))
                    } else if (srcNode.isDirectory) {
                        outputLines.add(TerminalLine("cp: omitting directory '$srcPath'", LineType.ERROR))
                    } else {
                        val srcFile = srcNode as VNode.VFile
                        // Resolve destination parent directory and new filename
                        val destNode = fs.resolvePath(destPath)
                        if (destNode != null && destNode.isDirectory) {
                            // Copying into existing directory
                            val destDir = destNode as VNode.VDirectory
                            if (destDir.children.containsKey(srcFile.name)) {
                                outputLines.add(TerminalLine("cp: destination file already exists", LineType.ERROR))
                            } else {
                                destDir.add(VNode.VFile(srcFile.name, srcFile.content, srcFile.permissions, srcFile.owner, srcFile.group))
                                outputLines.add(TerminalLine("cp: copied '$srcPath' to '${destPath}/${srcFile.name}'"))
                            }
                        } else {
                            // Copying as raw filename
                            val lastSlash = destPath.lastIndexOf('/')
                            val destParentPath = if (lastSlash != -1) destPath.substring(0, lastSlash) else ""
                            val destFileName = if (lastSlash != -1) destPath.substring(lastSlash + 1) else destPath

                            val destParentNode = if (destParentPath.isEmpty()) fs.currentDir else fs.resolvePath(destParentPath)
                            if (destParentNode == null || !destParentNode.isDirectory) {
                                outputLines.add(TerminalLine("cp: cannot create '$destPath': Parent directory not found", LineType.ERROR))
                            } else {
                                val destParentDir = destParentNode as VNode.VDirectory
                                destParentDir.add(VNode.VFile(destFileName, srcFile.content, srcFile.permissions, srcFile.owner, srcFile.group))
                                outputLines.add(TerminalLine("cp: copied '$srcPath' to '$destPath'"))
                            }
                        }
                    }
                }
            }
            "mv" -> {
                if (args.size < 2) {
                    outputLines.add(TerminalLine("mv: missing operand", LineType.ERROR))
                } else {
                    val srcPath = args[0]
                    val destPath = args[1]
                    val srcNode = fs.resolvePath(srcPath)

                    if (srcNode == null) {
                        outputLines.add(TerminalLine("mv: cannot stat '$srcPath': No such file or directory", LineType.ERROR))
                    } else if (srcNode == fs.root) {
                        outputLines.add(TerminalLine("mv: cannot move root directory!", LineType.ERROR))
                    } else {
                        val destNode = fs.resolvePath(destPath)
                        val originalParent = srcNode.parent ?: fs.root
                        
                        // If moving into directory
                        if (destNode != null && destNode.isDirectory) {
                            val destDir = destNode as VNode.VDirectory
                            originalParent.remove(srcNode.name)
                            destDir.add(srcNode)
                            outputLines.add(TerminalLine("mv: moved '$srcPath' to '${destPath}/${srcNode.name}'"))
                        } else {
                            // Rename/Move to exact target path
                            val lastSlash = destPath.lastIndexOf('/')
                            val destParentPath = if (lastSlash != -1) destPath.substring(0, lastSlash) else ""
                            val destFileName = if (lastSlash != -1) destPath.substring(lastSlash + 1) else destPath

                            val destParentNode = if (destParentPath.isEmpty()) fs.currentDir else fs.resolvePath(destParentPath)
                            if (destParentNode == null || !destParentNode.isDirectory) {
                                outputLines.add(TerminalLine("mv: cannot move to '$destPath': Parent path does not exist", LineType.ERROR))
                            } else {
                                val destParentDir = destParentNode as VNode.VDirectory
                                originalParent.remove(srcNode.name)
                                // Handle rename
                                val renamedNode = if (srcNode is VNode.VFile) {
                                    VNode.VFile(destFileName, srcNode.content, srcNode.permissions, srcNode.owner, srcNode.group)
                                } else {
                                    val d = VNode.VDirectory(destFileName, srcNode.permissions, (srcNode as VNode.VDirectory).owner, srcNode.group)
                                    // Move children
                                    for ((k, v) in srcNode.children) {
                                        d.add(v)
                                    }
                                    d
                                }
                                destParentDir.add(renamedNode)
                                outputLines.add(TerminalLine("mv: renamed '$srcPath' to '$destPath'"))
                            }
                        }
                    }
                }
            }
            "chmod" -> {
                if (args.size < 2) {
                    outputLines.add(TerminalLine("chmod: missing operand", LineType.ERROR))
                } else {
                    val perms = args[0]
                    val file = args[1]
                    val node = fs.resolvePath(file)
                    if (node == null) {
                        outputLines.add(TerminalLine("chmod: cannot access '$file': No such file or directory", LineType.ERROR))
                    } else {
                        // Simply replace/simulate permissions string update
                        val prefix = if (node.isDirectory) "d" else "-"
                        val cleanPerms = when (perms) {
                            "755", "+x" -> "rwxr-xr-x"
                            "777" -> "rwxrwxrwx"
                            "600" -> "rw-------"
                            "644" -> "rw-r--r--"
                            else -> perms.padStart(9, '-')
                        }
                        node.permissions = "$prefix$cleanPerms"
                        outputLines.add(TerminalLine("chmod: permissions updated for '$file' to ${node.permissions}"))
                    }
                }
            }
            "exit" -> {
                runBootSequence()
                return
            }
            else -> {
                // If it looks like a path run (e.g., ./foo or /bin/ls)
                val resolvedNode = fs.resolvePath(cmd)
                if (resolvedNode != null && !resolvedNode.isDirectory) {
                    val file = resolvedNode as VNode.VFile
                    if (file.permissions.contains("rwxr-xr-x") || file.permissions.contains("x")) {
                        outputLines.add(TerminalLine("Executing micro binary ${file.name}:"))
                        outputLines.add(TerminalLine(file.content))
                    } else {
                        outputLines.add(TerminalLine("sh: permission denied: ${file.name}", LineType.ERROR))
                    }
                } else {
                    outputLines.add(TerminalLine("sh: $cmd: command not found", LineType.ERROR))
                }
            }
        }

        // Add execution output and restore prompt input line
        _terminalLines.value = _terminalLines.value + outputLines + TerminalLine("/# ", LineType.INPUT)
    }

    private fun isCurrentDirPathDeleted(node: VNode): Boolean {
        var temp: VNode.VDirectory? = fs.currentDir
        while (temp != null) {
            if (temp == node) return true
            temp = temp.parent
        }
        return false
    }

    // High fidelity feedback sounds
    fun playClickSound(frequency: Int = 1400) {
        if (!_soundEnabled.value) return
        viewModelScope.launch {
            playBeep(frequency, 5)
        }
    }

    // Tone Synth helper
    private fun playBeep(freqHz: Int, durationMs: Int) {
        if (!_soundEnabled.value) return
        thread {
            try {
                val sampleRate = 8000
                val count = sampleRate * durationMs / 1000
                val samples = ShortArray(count)
                
                // Pure sine waves generator
                for (i in 0 until count) {
                    val angle = 2.0 * Math.PI * i / (sampleRate / freqHz)
                    // Apply a brief fadeout envelope to avoid audio click pops
                    val envelope = if (i > count * 0.8) {
                        (count - i).toDouble() / (count * 0.2)
                    } else {
                        1.0
                    }
                    samples[i] = (Math.sin(angle) * 32767.0 * 0.08 * envelope).toInt().toShort()
                }

                val track = AudioTrack(
                    AudioManager.STREAM_SYSTEM,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    count * 2,
                    AudioTrack.MODE_STATIC
                )
                track.write(samples, 0, count)
                track.play()
                Thread.sleep(durationMs.toLong() + 20)
                track.release()
            } catch (e: Exception) {
                // Audio rendering error catcher
            }
        }
    }
}
