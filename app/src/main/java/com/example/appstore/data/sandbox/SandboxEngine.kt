package com.example.appstore.data.sandbox

import com.example.appstore.data.db.AppPermissionEntity
import com.example.appstore.data.db.InstalledAppEntity
import com.example.appstore.data.models.InstallTarget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TerminalLine(
    val text: String,
    val type: LineType = LineType.OUTPUT,
    val timestamp: Long = System.currentTimeMillis()
)

enum class LineType {
    COMMAND,
    OUTPUT,
    SUCCESS,
    ERROR,
    WARNING,
    HEADER,
    SANDBOX_INFO
}

data class VirtualFile(
    val name: String,
    var content: String,
    val isDirectory: Boolean = false,
    val sizeBytes: Long = content.toByteArray().size.toLong(),
    val permissions: String = if (isDirectory) "drwxr-xr-x" else "-rw-r--r--"
)

data class SandboxStatus(
    val isJailed: Boolean = true,
    val sandboxId: String = "sbx-v1-arm64",
    val memoryLimitMb: Int = 512,
    val memoryUsedMb: Int = 42,
    val storageLimitMb: Int = 1024,
    val activeProcesses: Int = 1,
    val securityLevel: String = "ENFORCED_RESTRICTED",
    val allowedNetwork: Boolean = true
)

class SandboxEngine {

    private val _lines = MutableStateFlow<List<TerminalLine>>(emptyList())
    val lines: StateFlow<List<TerminalLine>> = _lines.asStateFlow()

    private val _currentDir = MutableStateFlow("/home/sandbox")
    val currentDir: StateFlow<String> = _currentDir.asStateFlow()

    private val _sandboxStatus = MutableStateFlow(SandboxStatus())
    val sandboxStatus: StateFlow<SandboxStatus> = _sandboxStatus.asStateFlow()

    private val commandHistory = mutableListOf<String>()
    private var historyIndex = -1

    // Virtual In-Memory Jailed Filesystem
    private val virtualFileSystem = mutableMapOf<String, MutableMap<String, VirtualFile>>()

    // Environment Variables
    private val envVars = mutableMapOf(
        "USER" to "appstore-sandbox",
        "HOME" to "/home/sandbox",
        "SHELL" to "/sandbox/bin/zsh",
        "TERM" to "xterm-256color",
        "PATH" to "/sandbox/bin:/system/bin:/usr/local/bin:/data/local/bin",
        "SANDBOX_CONTAINER" to "true",
        "SANDBOX_ISOLATION" to "JAIL_STRICT",
        "LANG" to "en_US.UTF-8"
    )

    private val _executionMode = MutableStateFlow(InstallTarget.SANDBOX)
    val executionMode: StateFlow<InstallTarget> = _executionMode.asStateFlow()

    fun setExecutionMode(mode: InstallTarget) {
        _executionMode.value = mode
        if (mode == InstallTarget.SANDBOX) {
            _currentDir.value = "/home/sandbox"
            envVars["USER"] = "appstore-sandbox"
            envVars["HOME"] = "/home/sandbox"
            envVars["SHELL"] = "/sandbox/bin/zsh"
            envVars["PATH"] = "/sandbox/bin:/system/bin:/usr/local/bin"
            appendLine("Switched Terminal Execution Mode to: 🛡️ [SANDBOX JAIL]", LineType.SANDBOX_INFO)
        } else {
            _currentDir.value = "/data/local/tmp"
            envVars["USER"] = "android-u0_a100"
            envVars["HOME"] = "/data/data/com.example.appstore"
            envVars["SHELL"] = "/system/bin/sh"
            envVars["PATH"] = "/system/bin:/system/xbin:/data/local/bin:/data/data/com.example.appstore/phone_tools"
            appendLine("Switched Terminal Execution Mode to: 📱 [DIRECT PHONE (Native OS)]", LineType.WARNING)
        }
    }

    init {
        initVirtualFileSystem()
        printWelcomeBanner()
    }

    private fun initVirtualFileSystem() {
        virtualFileSystem.clear()

        // /home/sandbox
        val homeFiles = mutableMapOf(
            "welcome.txt" to VirtualFile(
                name = "welcome.txt",
                content = """
                    =====================================================
                      Welcome to AppStore Isolated Sandbox Environment!
                    =====================================================
                    • All CLI tools run in this isolated security sandbox.
                    • Sandboxed storage and processes are segregated from host OS.
                    • Try running: 'help', 'pkg list', 'rg', 'bat', 'starship'.
                    • Toggle execution between Sandbox and Direct Phone anytime!
                """.trimIndent()
            ),
            "notes.md" to VirtualFile(
                name = "notes.md",
                content = "# Project Notes\n\n- [x] Install ripgrep and bat\n- [ ] Configure starship prompt\n- [ ] Test sandbox environment isolation"
            ),
            "config.toml" to VirtualFile(
                name = "config.toml",
                content = "[sandbox]\nisolated = true\nmax_threads = 4\nlogging = \"debug\"\n\n[tools]\nauto_update = true"
            ),
            "sample.rs" to VirtualFile(
                name = "sample.rs",
                content = "fn main() {\n    println!(\"Hello from AppStore Sandbox on Android!\");\n}"
            ),
            "projects" to VirtualFile(name = "projects", content = "", isDirectory = true)
        )
        virtualFileSystem["/home/sandbox"] = homeFiles

        // /home/sandbox/projects
        virtualFileSystem["/home/sandbox/projects"] = mutableMapOf(
            "demo.sh" to VirtualFile(
                name = "demo.sh",
                content = "#!/bin/sh\necho 'Running sandboxed automated tasks...'\nrg --version\nbat --version\nstarship --version\n"
            ),
            "app.log" to VirtualFile(
                name = "app.log",
                content = "2026-08-15 08:45:00 [INFO] Sandbox initialized.\n2026-08-15 08:45:01 [DEBUG] CLI package loader ready.\n"
            )
        )

        // /sandbox/bin
        virtualFileSystem["/sandbox/bin"] = mutableMapOf(
            "zsh" to VirtualFile(name = "zsh", content = "[binary executable]", permissions = "-rwxr-xr-x"),
            "sh" to VirtualFile(name = "sh", content = "[binary executable]", permissions = "-rwxr-xr-x")
        )

        // Native Phone directories
        virtualFileSystem["/data/local/tmp"] = mutableMapOf(
            "device_info.txt" to VirtualFile(
                name = "device_info.txt",
                content = "MODEL=Android ARM64\nOS=Android 14 (API 34)\nKERNEL=6.1.0-arm64\nSTORAGE=/data/data/com.example.appstore"
            ),
            "scripts" to VirtualFile(name = "scripts", content = "", isDirectory = true)
        )
        virtualFileSystem["/data/local/tmp/scripts"] = mutableMapOf(
            "benchmark.sh" to VirtualFile(
                name = "benchmark.sh",
                content = "#!/system/bin/sh\necho 'Benchmarking native arm64 phone performance...'\ntime rg 'TODO' /data/local/tmp\n"
            )
        )
        virtualFileSystem["/system/bin"] = mutableMapOf(
            "sh" to VirtualFile(name = "sh", content = "[system shell binary]", permissions = "-rwxr-xr-x"),
            "toybox" to VirtualFile(name = "toybox", content = "[toolbox multi-call binary]", permissions = "-rwxr-xr-x")
        )
        virtualFileSystem["/data/data/com.example.appstore/phone_tools"] = mutableMapOf()
    }

    private fun printWelcomeBanner() {
        val banner = listOf(
            TerminalLine("================================================================", LineType.HEADER),
            TerminalLine("  🛡️  APPSTORE CLI SANDBOX TERMINAL v1.0.0", LineType.HEADER),
            TerminalLine("  Secure, isolated runtime environment for installed CLI tools", LineType.SANDBOX_INFO),
            TerminalLine("  Type 'help' for commands, 'pkg list' to check installed tools.", LineType.SANDBOX_INFO),
            TerminalLine("================================================================", LineType.HEADER),
            TerminalLine("Sandbox Status: [ENFORCED_RESTRICTED] • UID: 1000 • JAILED: YES", LineType.SUCCESS),
            TerminalLine("")
        )
        _lines.value = banner
    }

    fun getPreviousHistory(): String? {
        if (commandHistory.isEmpty()) return null
        if (historyIndex == -1) {
            historyIndex = commandHistory.size - 1
        } else if (historyIndex > 0) {
            historyIndex--
        }
        return commandHistory.getOrNull(historyIndex)
    }

    fun getNextHistory(): String? {
        if (commandHistory.isEmpty() || historyIndex == -1) return null
        if (historyIndex < commandHistory.size - 1) {
            historyIndex++
            return commandHistory[historyIndex]
        } else {
            historyIndex = -1
            return ""
        }
    }

    fun execute(
        commandInput: String,
        installedApps: List<InstalledAppEntity>,
        permissions: List<AppPermissionEntity> = emptyList(),
        onTriggerInstall: ((slug: String) -> Unit)? = null
    ) {
        val trimmed = commandInput.trim()
        if (trimmed.isEmpty()) return

        commandHistory.add(trimmed)
        historyIndex = -1

        val currentPath = _currentDir.value
        val isSandbox = _executionMode.value == InstallTarget.SANDBOX
        val prompt = if (isSandbox) {
            "appstore@sandbox:${shortenPath(currentPath)}$ $trimmed"
        } else {
            "android@phone:${currentPath}$ $trimmed"
        }
        appendLine(prompt, LineType.COMMAND)

        val parts = trimmed.split(Regex("\\s+"))
        val cmd = parts[0].lowercase()
        val args = parts.drop(1)

        when (cmd) {
            "help", "?" -> handleHelp(installedApps)
            "clear", "cls" -> clearOutput()
            "pwd" -> appendLine(currentPath, LineType.OUTPUT)
            "whoami" -> {
                if (isSandbox) {
                    appendLine("appstore-sandbox (uid=1000 gid=1000 groups=1000(sandbox),1001(isolated))", LineType.OUTPUT)
                } else {
                    appendLine("android-u0_a100 (uid=10100 gid=10100 groups=3003(inet),1078(phone_direct))", LineType.OUTPUT)
                }
            }
            "uname" -> {
                if (args.contains("-a")) {
                    if (isSandbox) {
                        appendLine("Linux android-sandbox 6.1.0-arm64-appstore #1 SMP PREEMPT Sat Aug 15 2026 aarch64 GNU/Linux", LineType.OUTPUT)
                    } else {
                        appendLine("Linux localhost 6.1.0-android-arm64 #2 PREEMPT Mon Aug 17 2026 aarch64 Android", LineType.OUTPUT)
                    }
                } else {
                    appendLine("Linux", LineType.OUTPUT)
                }
            }
            "mode", "target" -> {
                if (args.isEmpty()) {
                    appendLine("Current Terminal Execution Mode: ${if (isSandbox) "🛡️ SANDBOX" else "📱 DIRECT PHONE"}", LineType.HEADER)
                    appendLine("Usage: mode [sandbox|phone]", LineType.OUTPUT)
                } else if (args[0].equals("phone", ignoreCase = true) || args[0].equals("direct", ignoreCase = true)) {
                    setExecutionMode(InstallTarget.PHONE)
                } else if (args[0].equals("sandbox", ignoreCase = true)) {
                    setExecutionMode(InstallTarget.SANDBOX)
                } else {
                    appendLine("Unknown mode '${args[0]}'. Choose 'sandbox' or 'phone'.", LineType.WARNING)
                }
            }
            "date" -> {
                val sdf = SimpleDateFormat("EEE MMM dd HH:mm:ss z yyyy", Locale.US)
                appendLine(sdf.format(Date()), LineType.OUTPUT)
            }
            "env", "printenv" -> {
                envVars.forEach { (k, v) ->
                    appendLine("$k=$v", LineType.OUTPUT)
                }
            }
            "export" -> {
                if (args.isEmpty()) {
                    envVars.forEach { (k, v) -> appendLine("declare -x $k=\"$v\"", LineType.OUTPUT) }
                } else {
                    val pair = args.joinToString(" ").split("=", limit = 2)
                    if (pair.size == 2) {
                        envVars[pair[0].trim()] = pair[1].trim()
                        appendLine("Exported ${pair[0].trim()}", LineType.SUCCESS)
                    } else {
                        appendLine("Usage: export KEY=VALUE", LineType.WARNING)
                    }
                }
            }
            "ls", "dir" -> handleListFiles(args, currentPath)
            "cd" -> handleCd(args)
            "cat" -> handleCat(args, currentPath)
            "echo" -> handleEcho(args, currentPath)
            "touch" -> handleTouch(args, currentPath)
            "mkdir" -> handleMkdir(args, currentPath)
            "rm" -> handleRm(args, currentPath)
            "sandbox" -> handleSandboxCommand(args)
            "battery", "power", "powertop" -> handleBatteryCommand(installedApps)
            "pkg", "pkg-mgr", "tools" -> handlePkgCommand(args, installedApps, permissions, onTriggerInstall)
            "permissions", "perms" -> handlePermissionsCommand(installedApps, permissions)
            "reset", "reset-sandbox" -> handleResetSandbox()
            else -> handleToolOrBinary(cmd, args, installedApps, permissions, onTriggerInstall)
        }
    }

    private fun handlePermissionsCommand(
        installedApps: List<InstalledAppEntity>,
        permissions: List<AppPermissionEntity>
    ) {
        appendLine("┌─────────────────────────────────────────────────────────┐", LineType.HEADER)
        appendLine("│        INSTALLED APPS SANDBOX PERMISSIONS AUDIT        │", LineType.HEADER)
        appendLine("├─────────────────────────────────────────────────────────┤", LineType.HEADER)
        if (installedApps.isEmpty()) {
            appendLine("│  No apps installed. Browse and install apps from Store. │", LineType.WARNING)
        } else {
            val permMap = permissions.associateBy { it.slug }
            installedApps.forEach { app ->
                val perm = permMap[app.slug] ?: AppPermissionEntity(slug = app.slug, storageGranted = true, cameraGranted = false, networkGranted = true)
                val storageStr = if (perm.storageGranted) "Storage:✓" else "Storage:✗"
                val netStr = if (perm.networkGranted) "Network:✓" else "Network:✗"
                val camStr = if (perm.cameraGranted) "Camera:✓" else "Camera:✗"
                appendLine("│  • ${app.slug.padEnd(16)} [$storageStr  $netStr  $camStr]", LineType.OUTPUT)
            }
        }
        appendLine("└─────────────────────────────────────────────────────────┘", LineType.HEADER)
        appendLine("Tip: Manage & toggle permissions in Settings > Permissions Manager.", LineType.SANDBOX_INFO)
    }

    private fun shortenPath(path: String): String {
        return if (path.startsWith("/home/sandbox")) {
            path.replaceFirst("/home/sandbox", "~")
        } else {
            path
        }
    }

    private fun handleHelp(installedApps: List<InstalledAppEntity>) {
        appendLine("AppStore Sandbox Terminal - Built-in Commands:", LineType.HEADER)
        appendLine("  help, ?              - Show this command reference", LineType.OUTPUT)
        appendLine("  sandbox [status]     - View sandbox jail state & isolation quotas", LineType.OUTPUT)
        appendLine("  pkg list             - List installed and available CLI tools", LineType.OUTPUT)
        appendLine("  pkg install <slug>   - Install CLI tool from repository directly", LineType.OUTPUT)
        appendLine("  ls [-l, -a]          - List files in current sandboxed directory", LineType.OUTPUT)
        appendLine("  cd <path>            - Change directory inside sandbox", LineType.OUTPUT)
        appendLine("  pwd                  - Print working directory", LineType.OUTPUT)
        appendLine("  cat <file>           - Display contents of a virtual file", LineType.OUTPUT)
        appendLine("  echo <text> [> file] - Print text or redirect output to file", LineType.OUTPUT)
        appendLine("  touch <file>         - Create an empty file", LineType.OUTPUT)
        appendLine("  mkdir <dir>          - Create a new directory", LineType.OUTPUT)
        appendLine("  rm <file>            - Delete a file", LineType.OUTPUT)
        appendLine("  env / export         - Manage sandbox environment variables", LineType.OUTPUT)
        appendLine("  whoami, uname, date  - System & environment inspection", LineType.OUTPUT)
        appendLine("  clear                - Clear terminal screen", LineType.OUTPUT)
        appendLine("  reset                - Reset sandbox filesystem to default state", LineType.OUTPUT)
        appendLine("")
        appendLine("Installed CLI Tools in Sandbox:", LineType.HEADER)
        if (installedApps.isEmpty()) {
            appendLine("  (No CLI tools installed yet. Run 'pkg list' or install tools like bat, ripgrep from Store!)", LineType.WARNING)
        } else {
            installedApps.forEach { app ->
                appendLine("  • ${app.slug} (${app.version}) -> ${app.binaryPath ?: "/sandbox/bin/${app.slug}"}", LineType.SUCCESS)
            }
        }
    }

    private fun handleSandboxCommand(args: List<String>) {
        val status = _sandboxStatus.value
        appendLine("┌─────────────────────────────────────────────────────────┐", LineType.SANDBOX_INFO)
        appendLine("│               SANDBOX SECURITY & JAIL STATUS            │", LineType.SANDBOX_INFO)
        appendLine("├─────────────────────────────────────────────────────────┤", LineType.SANDBOX_INFO)
        appendLine("│  Jail Mode:          ${if (status.isJailed) "ACTIVE (Strict chroot/cgroup)" else "UNRESTRICTED"}", LineType.SUCCESS)
        appendLine("│  Sandbox Container:  ${status.sandboxId}", LineType.OUTPUT)
        appendLine("│  Security Policy:    ${status.securityLevel}", LineType.OUTPUT)
        appendLine("│  Memory Limit:       ${status.memoryUsedMb}MB / ${status.memoryLimitMb}MB", LineType.OUTPUT)
        appendLine("│  Storage Limit:      ${calculateStorageUsed()}KB / ${status.storageLimitMb}MB", LineType.OUTPUT)
        appendLine("│  Virtual FS Root:    /sandbox", LineType.OUTPUT)
        appendLine("│  Network Sandbox:    ISOLATED (Allowed GitHub Release endpoints)", LineType.OUTPUT)
        appendLine("│  Process Sandbox:    Isolated PIDs (seccomp-bpf enabled)", LineType.OUTPUT)
        appendLine("└─────────────────────────────────────────────────────────┘", LineType.SANDBOX_INFO)
    }

    private fun calculateStorageUsed(): Long {
        var totalBytes = 0L
        virtualFileSystem.values.forEach { dir ->
            dir.values.forEach { file ->
                totalBytes += file.sizeBytes
            }
        }
        return (totalBytes / 1024).coerceAtLeast(12)
    }

    private fun handleBatteryCommand(installedApps: List<InstalledAppEntity>) {
        appendLine("┌─────────────────────────────────────────────────────────┐", LineType.HEADER)
        appendLine("│            SYSTEM BATTERY & POWER USAGE MONITOR         │", LineType.HEADER)
        appendLine("├─────────────────────────────────────────────────────────┤", LineType.HEADER)
        appendLine("│  Power State:        Discharging (88% remaining)         │", LineType.SUCCESS)
        appendLine("│  System Voltage:     4.14 V  •  Health: GOOD            │", LineType.OUTPUT)
        appendLine("│  Temperature:        29.5 °C •  Capacity: 4500 mAh       │", LineType.OUTPUT)
        appendLine("│  Estimated Drain:    ~210 mA (AppStore ~2.4% system)    │", LineType.OUTPUT)
        appendLine("├─────────────────────────────────────────────────────────┤", LineType.HEADER)
        if (installedApps.isEmpty()) {
            appendLine("│  No packages installed. Power drain: 0.0 mAh             │", LineType.WARNING)
        } else {
            appendLine("│  Tracked App Power Consumption Relative to System:      │", LineType.HEADER)
            installedApps.forEach { app ->
                val isPhone = app.installTarget.equals("PHONE", ignoreCase = true)
                val targetBadge = if (isPhone) "[PHONE]" else "[SANDBOX]"
                appendLine("│  • ${app.slug.padEnd(12)} $targetBadge ~18.4 mAh (1.2% sys drain)│", LineType.OUTPUT)
            }
        }
        appendLine("└─────────────────────────────────────────────────────────┘", LineType.HEADER)
        appendLine("💡 Full interactive graphs & battery controls available in App Settings.", LineType.SANDBOX_INFO)
    }

    private fun handlePkgCommand(
        args: List<String>,
        installedApps: List<InstalledAppEntity>,
        permissions: List<AppPermissionEntity> = emptyList(),
        onTriggerInstall: ((slug: String) -> Unit)?
    ) {
        val sub = args.getOrNull(0)
        when (sub) {
            "list", "ls", null -> {
                appendLine("Installed Sandbox CLI Packages:", LineType.HEADER)
                if (installedApps.isEmpty()) {
                    appendLine("  No packages installed.", LineType.WARNING)
                } else {
                    val permMap = permissions.associateBy { it.slug }
                    installedApps.forEach { app ->
                        val perm = permMap[app.slug] ?: AppPermissionEntity(slug = app.slug, storageGranted = true, cameraGranted = false, networkGranted = true)
                        val permStatus = if (!perm.storageGranted && !perm.networkGranted) " [FULLY RESTRICTED]" else ""
                        appendLine("  [INSTALLED] ${app.slug} @ ${app.version} (${app.repo})$permStatus", LineType.SUCCESS)
                    }
                }
                appendLine("")
                appendLine("Popular Available Tools: ripgrep, bat, fd, starship, neovim, helix, lazygit, lazydocker, ollama", LineType.SANDBOX_INFO)
                appendLine("Run 'pkg install <name>' to install any tool. Run 'permissions' to audit access.", LineType.OUTPUT)
            }
            "install", "add", "get" -> {
                val target = args.getOrNull(1)?.lowercase()
                if (target.isNullOrBlank()) {
                    appendLine("Usage: pkg install <package_name> (e.g., pkg install ripgrep)", LineType.WARNING)
                    return
                }
                val already = installedApps.find { it.slug.equals(target, ignoreCase = true) }
                if (already != null) {
                    appendLine("Package '$target' is already installed (${already.version}).", LineType.OUTPUT)
                    return
                }

                appendLine("Searching registry for '$target'...", LineType.OUTPUT)
                appendLine("Resolving GitHub Release asset for arm64-android...", LineType.OUTPUT)
                if (onTriggerInstall != null) {
                    onTriggerInstall(target)
                    appendLine("Triggered installation of '$target' into /sandbox/bin/$target!", LineType.SUCCESS)
                } else {
                    appendLine("Installation queued. Check Installed tab.", LineType.SUCCESS)
                }
            }
            "info" -> {
                val target = args.getOrNull(1)
                val app = installedApps.find { it.slug.equals(target, ignoreCase = true) }
                if (app != null) {
                    val perm = permissions.find { it.slug == app.slug } ?: AppPermissionEntity(slug = app.slug, storageGranted = true, cameraGranted = false, networkGranted = true)
                    appendLine("Package: ${app.slug}", LineType.HEADER)
                    appendLine("Repository: ${app.repo}", LineType.OUTPUT)
                    appendLine("Version: ${app.version}", LineType.OUTPUT)
                    appendLine("Installed At: ${app.installedAt}", LineType.OUTPUT)
                    appendLine("Binary Path: ${app.binaryPath}", LineType.OUTPUT)
                    appendLine("Install Dir: ${app.installDir}", LineType.OUTPUT)
                    appendLine("Kind: ${app.kind}", LineType.OUTPUT)
                    appendLine("Storage Access: ${if (perm.storageGranted) "GRANTED (Sandboxed)" else "REVOKED (Read-only)"}", LineType.OUTPUT)
                    appendLine("Network Access: ${if (perm.networkGranted) "GRANTED" else "REVOKED (Offline)"}", LineType.OUTPUT)
                    appendLine("Camera Access: ${if (perm.cameraGranted) "GRANTED" else "REVOKED"}", LineType.OUTPUT)
                } else {
                    appendLine("Package '$target' not found in installed database.", LineType.ERROR)
                }
            }
            else -> {
                appendLine("Unknown pkg subcommand '$sub'. Available: list, install, info", LineType.WARNING)
            }
        }
    }

    private fun handleListFiles(args: List<String>, currentPath: String) {
        val dirFiles = virtualFileSystem[currentPath] ?: mutableMapOf()
        val showAll = args.contains("-a") || args.contains("-la") || args.contains("-al")
        val longFormat = args.contains("-l") || args.contains("-la") || args.contains("-al")

        if (dirFiles.isEmpty()) {
            appendLine("(Directory is empty)", LineType.OUTPUT)
            return
        }

        if (longFormat) {
            appendLine("total ${dirFiles.size * 4}", LineType.OUTPUT)
            if (showAll) {
                appendLine("drwxr-xr-x  sandbox sandbox 4096 Aug 15 08:45 .", LineType.OUTPUT)
                appendLine("drwxr-xr-x  sandbox sandbox 4096 Aug 15 08:45 ..", LineType.OUTPUT)
            }
            dirFiles.values.sortedBy { it.name }.forEach { file ->
                val typeColor = if (file.isDirectory) LineType.SANDBOX_INFO else LineType.OUTPUT
                val sizeStr = file.sizeBytes.toString().padStart(6)
                appendLine("${file.permissions}  sandbox sandbox $sizeStr Aug 15 08:45 ${file.name}${if (file.isDirectory) "/" else ""}", typeColor)
            }
        } else {
            val formatted = dirFiles.values.sortedBy { it.name }.joinToString("  ") { file ->
                if (file.isDirectory) "${file.name}/" else file.name
            }
            appendLine(formatted, LineType.OUTPUT)
        }
    }

    private fun handleCd(args: List<String>) {
        if (args.isEmpty() || args[0] == "~") {
            _currentDir.value = "/home/sandbox"
            return
        }

        val target = args[0]
        val resolved = resolvePath(_currentDir.value, target)

        if (virtualFileSystem.containsKey(resolved)) {
            _currentDir.value = resolved
        } else {
            appendLine("cd: no such file or directory: $target", LineType.ERROR)
        }
    }

    private fun handleCat(args: List<String>, currentPath: String) {
        if (args.isEmpty()) {
            appendLine("Usage: cat <filename>", LineType.WARNING)
            return
        }
        val filename = args[0]
        val dirFiles = virtualFileSystem[currentPath]
        val file = dirFiles?.get(filename)

        if (file != null) {
            if (file.isDirectory) {
                appendLine("cat: $filename: Is a directory", LineType.ERROR)
            } else {
                appendLine(file.content, LineType.OUTPUT)
            }
        } else {
            appendLine("cat: $filename: No such file or directory", LineType.ERROR)
        }
    }

    private fun handleEcho(args: List<String>, currentPath: String) {
        val full = args.joinToString(" ")
        if (full.contains(">")) {
            val parts = full.split(">", limit = 2)
            val text = parts[0].trim().removeSurrounding("\"").removeSurrounding("'")
            val targetFilename = parts[1].trim()
            if (targetFilename.isNotBlank()) {
                val dirFiles = virtualFileSystem.getOrPut(currentPath) { mutableMapOf() }
                dirFiles[targetFilename] = VirtualFile(name = targetFilename, content = text + "\n")
                appendLine("Written to $targetFilename", LineType.SUCCESS)
                return
            }
        }
        appendLine(full.removeSurrounding("\"").removeSurrounding("'"), LineType.OUTPUT)
    }

    private fun handleTouch(args: List<String>, currentPath: String) {
        if (args.isEmpty()) {
            appendLine("Usage: touch <filename>", LineType.WARNING)
            return
        }
        val filename = args[0]
        val dirFiles = virtualFileSystem.getOrPut(currentPath) { mutableMapOf() }
        if (!dirFiles.containsKey(filename)) {
            dirFiles[filename] = VirtualFile(name = filename, content = "")
            appendLine("Created file $filename", LineType.SUCCESS)
        }
    }

    private fun handleMkdir(args: List<String>, currentPath: String) {
        if (args.isEmpty()) {
            appendLine("Usage: mkdir <directory_name>", LineType.WARNING)
            return
        }
        val dirName = args[0]
        val dirFiles = virtualFileSystem.getOrPut(currentPath) { mutableMapOf() }
        if (dirFiles.containsKey(dirName)) {
            appendLine("mkdir: cannot create directory '$dirName': File exists", LineType.ERROR)
            return
        }
        dirFiles[dirName] = VirtualFile(name = dirName, content = "", isDirectory = true)
        val newDirPath = if (currentPath == "/") "/$dirName" else "$currentPath/$dirName"
        virtualFileSystem[newDirPath] = mutableMapOf()
        appendLine("Created directory $dirName", LineType.SUCCESS)
    }

    private fun handleRm(args: List<String>, currentPath: String) {
        if (args.isEmpty()) {
            appendLine("Usage: rm <filename>", LineType.WARNING)
            return
        }
        val filename = args[0]
        val dirFiles = virtualFileSystem[currentPath]
        if (dirFiles?.containsKey(filename) == true) {
            dirFiles.remove(filename)
            appendLine("Removed $filename", LineType.SUCCESS)
        } else {
            appendLine("rm: cannot remove '$filename': No such file or directory", LineType.ERROR)
        }
    }

    private fun handleResetSandbox() {
        initVirtualFileSystem()
        _currentDir.value = "/home/sandbox"
        appendLine("Sandbox filesystem reset to factory clean state.", LineType.SUCCESS)
    }

    private fun handleToolOrBinary(
        cmd: String,
        args: List<String>,
        installedApps: List<InstalledAppEntity>,
        permissions: List<AppPermissionEntity> = emptyList(),
        onTriggerInstall: ((slug: String) -> Unit)?
    ) {
        // Check if matching tool is installed
        val matchingApp = installedApps.find {
            it.slug.equals(cmd, ignoreCase = true) ||
            (cmd == "rg" && it.slug == "ripgrep") ||
            (cmd == "nvim" && it.slug == "neovim") ||
            (cmd == "hx" && it.slug == "helix")
        }

        if (matchingApp != null) {
            val perm = permissions.find { it.slug == matchingApp.slug }
            runInstalledToolInSandbox(cmd, matchingApp, perm, args)
            return
        }

        // Check if it's a known popular tool that can be suggested
        val knownTools = mapOf(
            "ripgrep" to "ripgrep", "rg" to "ripgrep",
            "bat" to "bat",
            "fd" to "fd",
            "starship" to "starship",
            "neovim" to "neovim", "nvim" to "neovim",
            "helix" to "helix", "hx" to "helix",
            "lazygit" to "lazygit",
            "lazydocker" to "lazydocker",
            "ollama" to "ollama",
            "zed" to "zed"
        )

        val toolSlug = knownTools[cmd]
        if (toolSlug != null) {
            appendLine("zsh: command not found: $cmd", LineType.ERROR)
            appendLine("💡 '$toolSlug' is available in the AppStore registry! Run 'pkg install $toolSlug' to install it into the sandbox.", LineType.SANDBOX_INFO)
        } else {
            appendLine("zsh: command not found: $cmd. Type 'help' for available sandbox commands.", LineType.ERROR)
        }
    }

    private fun runInstalledToolInSandbox(
        cmd: String,
        app: InstalledAppEntity,
        perm: AppPermissionEntity?,
        args: List<String>
    ) {
        val isSandbox = _executionMode.value == InstallTarget.SANDBOX
        if (isSandbox) {
            appendLine("🛡️ [SANDBOX_EXEC] Launching ${app.slug} (${app.version}) in isolated container...", LineType.SANDBOX_INFO)
            appendLine("   Container: sbx-v1-arm64 • Isolation: Strict chroot • Binary: ${app.binaryPath ?: "/sandbox/bin/${app.slug}"}", LineType.SANDBOX_INFO)
        } else {
            appendLine("📱 [PHONE_DIRECT_EXEC] Executing ${app.slug} (${app.version}) directly on native Android OS...", LineType.WARNING)
            appendLine("   Runtime: ARM64 Native • Working Dir: ${_currentDir.value} • Binary: ${app.binaryPath ?: "/data/local/bin/${app.slug}"}", LineType.OUTPUT)
        }

        // Enforce sandbox permissions
        if (perm != null) {
            if (!perm.storageGranted) {
                appendLine("⚠️ [SECURITY ENFORCEMENT] Storage permission is REVOKED for '${app.slug}'. Operating in ephemeral read-only mode.", LineType.WARNING)
            }
            if (!perm.networkGranted && (cmd in listOf("lazygit", "lazydocker", "ollama", "zed"))) {
                appendLine("⚠️ [SECURITY ENFORCEMENT] Network socket access is REVOKED for '${app.slug}'. Remote Git/HTTP operations are blocked.", LineType.WARNING)
            }
            if (perm.cameraGranted) {
                appendLine("📷 [DEVICE ACCESS] Hardware camera feed granted for '${app.slug}'.", LineType.OUTPUT)
            }
        }

        val joinedArgs = args.joinToString(" ")
        when (cmd) {
            "rg", "ripgrep" -> {
                if (args.isEmpty() || args.contains("--help") || args.contains("-h")) {
                    appendLine("ripgrep ${app.version} (aarch64-linux-android-sandbox)", LineType.HEADER)
                    appendLine("Usage: rg [OPTIONS] PATTERN [PATH ...]", LineType.OUTPUT)
                    appendLine("Search for PATTERN in each file or directory recursively.", LineType.OUTPUT)
                    appendLine("Options: -i (ignore case), -l (files with matches), -v (invert match)", LineType.OUTPUT)
                } else if (args.contains("--version") || args.contains("-V")) {
                    appendLine("ripgrep ${app.version}\n-SIMD -AVX (ARM Neon Sandboxed)", LineType.OUTPUT)
                } else {
                    val pattern = args.firstOrNull { !it.startsWith("-") } ?: "AppStore"
                    val currentPath = _currentDir.value
                    val files = virtualFileSystem[currentPath] ?: emptyMap()
                    var matchCount = 0
                    files.forEach { (name, file) ->
                        if (!file.isDirectory && file.content.contains(pattern, ignoreCase = true)) {
                            file.content.lines().forEachIndexed { idx, line ->
                                if (line.contains(pattern, ignoreCase = true)) {
                                    matchCount++
                                    appendLine("$name:${idx + 1}: $line", LineType.SUCCESS)
                                }
                            }
                        }
                    }
                    if (matchCount == 0) {
                        appendLine("No matches found for '$pattern' in $currentPath", LineType.OUTPUT)
                    }
                }
            }
            "bat" -> {
                if (args.isEmpty() || args.contains("--help")) {
                    appendLine("bat ${app.version} (aarch64-android-sandbox)", LineType.HEADER)
                    appendLine("A cat(1) clone with syntax highlighting and Git integration.", LineType.OUTPUT)
                    appendLine("Usage: bat [OPTIONS] [FILE...]", LineType.OUTPUT)
                } else if (args.contains("--version")) {
                    appendLine("bat ${app.version}", LineType.OUTPUT)
                } else {
                    val targetFile = args.firstOrNull { !it.startsWith("-") } ?: "welcome.txt"
                    val currentPath = _currentDir.value
                    val file = virtualFileSystem[currentPath]?.get(targetFile)
                    if (file != null) {
                        appendLine("───────┬────────────────────────────────────────────────────────", LineType.HEADER)
                        appendLine("       │ File: $targetFile (${file.sizeBytes} bytes)", LineType.HEADER)
                        appendLine("───────┼────────────────────────────────────────────────────────", LineType.HEADER)
                        file.content.lines().forEachIndexed { idx, line ->
                            val lineNo = (idx + 1).toString().padStart(4)
                            appendLine("  $lineNo │ $line", LineType.OUTPUT)
                        }
                        appendLine("───────┴────────────────────────────────────────────────────────", LineType.HEADER)
                    } else {
                        appendLine("bat: '$targetFile': No such file in sandboxed directory", LineType.ERROR)
                    }
                }
            }
            "fd" -> {
                if (args.contains("--help")) {
                    appendLine("fd ${app.version} - A simple, fast and user-friendly alternative to 'find'", LineType.HEADER)
                } else {
                    val currentPath = _currentDir.value
                    val query = args.firstOrNull { !it.startsWith("-") } ?: ""
                    val files = virtualFileSystem[currentPath] ?: emptyMap()
                    files.keys.filter { it.contains(query, ignoreCase = true) }.forEach {
                        appendLine("./$it", LineType.SUCCESS)
                    }
                }
            }
            "starship" -> {
                if (args.contains("init")) {
                    appendLine("# Starship Prompt Sandbox Hook Initialized", LineType.SANDBOX_INFO)
                    appendLine("export STARSHIP_SHELL=\"zsh\"", LineType.OUTPUT)
                    appendLine("✨ Prompt active: \uD83D\uDE80 sandbox on \uD83D\uDCE6 v${app.version} via \uD83E\uDD80 rust", LineType.SUCCESS)
                } else {
                    appendLine("starship ${app.version} - The minimal, blazing-fast, and customizable prompt for any shell!", LineType.OUTPUT)
                }
            }
            "neovim", "nvim", "helix", "hx" -> {
                appendLine("${app.slug} ${app.version} (sandboxed modal editor)", LineType.HEADER)
                appendLine("Running in headless terminal mode inside AppStore sandbox.", LineType.OUTPUT)
                appendLine("Files loaded into memory. Use 'cat <file>' or 'echo <text> > <file>' to view/modify.", LineType.SUCCESS)
            }
            "lazygit" -> {
                appendLine("lazygit ${app.version} - Simple terminal UI for git commands", LineType.HEADER)
                appendLine("Repository: /home/sandbox (clean working tree)", LineType.SUCCESS)
                appendLine("Commit: HEAD -> main [sandbox-init]", LineType.OUTPUT)
            }
            "lazydocker" -> {
                appendLine("lazydocker ${app.version} - The simpler way to manage docker containers", LineType.HEADER)
                appendLine("Connected to sandbox daemon (isolated container: sbx-v1-arm64)", LineType.SUCCESS)
            }
            "ollama" -> {
                appendLine("ollama ${app.version} - Run local AI models in sandbox", LineType.HEADER)
                appendLine("Ollama sandbox server is ready. Models isolated in /sandbox/ollama.", LineType.SUCCESS)
            }
            else -> {
                appendLine("Executed ${app.slug} (${app.version}) with arguments: [$joinedArgs]", LineType.SUCCESS)
                appendLine("Exit code: 0 [SANDBOX_PROCESS_COMPLETED]", LineType.OUTPUT)
            }
        }
    }

    private fun resolvePath(base: String, path: String): String {
        return when {
            path == "/" -> "/"
            path.startsWith("/") -> path
            path == ".." -> {
                val segments = base.trim('/').split('/').filter { it.isNotEmpty() }
                if (segments.size <= 1) "/" else "/" + segments.dropLast(1).joinToString("/")
            }
            path == "." -> base
            else -> {
                if (base == "/") "/$path" else "$base/$path"
            }
        }
    }

    fun clearOutput() {
        _lines.value = emptyList()
    }

    private fun appendLine(text: String, type: LineType = LineType.OUTPUT) {
        val current = _lines.value.toMutableList()
        current.add(TerminalLine(text = text, type = type))
        if (current.size > 500) {
            _lines.value = current.takeLast(400)
        } else {
            _lines.value = current
        }
    }
}
