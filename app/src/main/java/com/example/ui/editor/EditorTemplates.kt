package com.example.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DefaultProjectCategories
import com.example.data.WebNestPreferences
import com.example.data.WebProjectEntity
import com.example.engine.AiCodeParser
import com.example.engine.GlobalSearchMatch
import com.example.engine.ParsedCodeBlock
import com.example.engine.ProjectFileManager
import com.example.engine.ReplaceSummary
import com.example.ui.components.ClayCapsuleButton
import com.example.ui.components.ClayCapsuleChip
import com.example.ui.components.ClayCard
import com.example.ui.components.ClayIconBadge
import com.example.ui.components.ClaySunkenTextField
import com.example.ui.components.ProjectAppIcon
import com.example.ui.components.SectionEmptyPlaceholder
import com.example.ui.components.formatBytes
import com.example.ui.components.rememberClayPalette
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class WebStarterTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val html: String,
    val css: String,
    val js: String
)

object EditorTemplatesCatalog {
    val templates = listOf(
        WebStarterTemplate(
            id = "blank_html5",
            title = "Blank HTML5",
            subtitle = "Clean HTML5, stylesheet, and script skeleton",
            category = "Utilities",
            html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Playground</title>
                  <link rel="stylesheet" href="style.css">
                </head>
                <body>
                  <main class="container">
                    <h1>Hello WebNest</h1>
                    <p>Start building with HTML, CSS &amp; JavaScript.</p>
                    <button id="helloBtn">Run Action</button>
                  </main>
                  <script src="app.js"></script>
                </body>
                </html>
            """.trimIndent(),
            css = """
                * { box-sizing: border-box; }
                body {
                  margin: 0;
                  min-height: 100vh;
                  display: grid;
                  place-items: center;
                  padding: 24px;
                  font-family: system-ui, -apple-system, sans-serif;
                  background: #f4f6fb;
                  color: #1f2430;
                }
                .container {
                  width: 100%;
                  max-width: 420px;
                  background: #ffffff;
                  padding: 28px;
                  border-radius: 24px;
                  box-shadow: 0 14px 30px rgba(31, 36, 48, 0.08);
                }
                button {
                  margin-top: 12px;
                  padding: 10px 20px;
                  border: none;
                  border-radius: 999px;
                  background: #5b6af0;
                  color: #ffffff;
                  font-weight: 600;
                  cursor: pointer;
                }
            """.trimIndent(),
            js = """
                document.getElementById('helloBtn')?.addEventListener('click', () => {
                  console.log('WebNest Playground ready!');
                });
            """.trimIndent()
        ),
        WebStarterTemplate(
            id = "interactive_card",
            title = "Interactive Counter Card",
            subtitle = "Responsive soft card UI with stateful JS counter",
            category = "Utilities",
            html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Counter Card</title>
                  <link rel="stylesheet" href="style.css">
                </head>
                <body>
                  <section class="card">
                    <span class="badge">LIVE STATE</span>
                    <h1 id="countDisplay">0</h1>
                    <p>Tap controls below to update counter.</p>
                    <div class="actions">
                      <button id="decBtn">-1</button>
                      <button id="resetBtn" class="muted">Reset</button>
                      <button id="incBtn">+1</button>
                    </div>
                  </section>
                  <script src="app.js"></script>
                </body>
                </html>
            """.trimIndent(),
            css = """
                * { box-sizing: border-box; }
                body {
                  margin: 0;
                  min-height: 100vh;
                  display: grid;
                  place-items: center;
                  background: linear-gradient(145deg, #eef2ff, #f8fafc);
                  font-family: system-ui, sans-serif;
                  padding: 20px;
                }
                .card {
                  width: 100%;
                  max-width: 340px;
                  text-align: center;
                  background: #fff;
                  padding: 30px 22px;
                  border-radius: 28px;
                  box-shadow: 10px 10px 24px rgba(150,162,190,0.22), -6px -6px 16px #fff;
                }
                .badge {
                  display: inline-block;
                  background: #e0e7ff;
                  color: #4338ca;
                  font-size: 11px;
                  font-weight: 700;
                  padding: 4px 12px;
                  border-radius: 999px;
                }
                h1 { font-size: 56px; margin: 16px 0 8px; color: #1e293b; }
                .actions { display: flex; gap: 10px; justify-content: center; margin-top: 20px; }
                button {
                  flex: 1;
                  padding: 12px;
                  border: none;
                  border-radius: 999px;
                  background: #5b6af0;
                  color: #fff;
                  font-size: 15px;
                  font-weight: 600;
                  cursor: pointer;
                }
                button.muted { background: #e2e8f0; color: #334155; }
            """.trimIndent(),
            js = """
                let count = 0;
                const display = document.getElementById('countDisplay');
                const render = () => { display.textContent = String(count); };
                document.getElementById('incBtn').onclick = () => { count++; render(); };
                document.getElementById('decBtn').onclick = () => { count--; render(); };
                document.getElementById('resetBtn').onclick = () => { count = 0; render(); };
            """.trimIndent()
        ),
        WebStarterTemplate(
            id = "landing_hero",
            title = "Product Landing Page",
            subtitle = "Gradient hero section with feature cards and CTA",
            category = "Portfolio",
            html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Studio Landing</title>
                  <link rel="stylesheet" href="style.css">
                </head>
                <body>
                  <header class="hero">
                    <h1>Build fast offline web tools.</h1>
                    <p>Pure HTML, CSS, and JavaScript bundled into a sleek responsive layout.</p>
                    <button id="ctaBtn">Get Started</button>
                  </header>
                  <main class="grid">
                    <article class="tile"><h3>Responsive</h3><p>Adapts to phones, tablets &amp; desktops.</p></article>
                    <article class="tile"><h3>Zero Dependencies</h3><p>Runs locally at instant speed.</p></article>
                  </main>
                  <script src="app.js"></script>
                </body>
                </html>
            """.trimIndent(),
            css = """
                * { box-sizing: border-box; }
                body { margin: 0; font-family: system-ui, sans-serif; background: #f8fafc; color: #0f172a; padding: 20px; }
                .hero {
                  background: linear-gradient(135deg, #4f46e5, #7c3aed);
                  color: #fff;
                  padding: 36px 24px;
                  border-radius: 28px;
                  margin-bottom: 18px;
                }
                .hero h1 { margin: 0 0 10px; font-size: 28px; }
                .hero p { margin: 0 0 18px; opacity: 0.9; line-height: 1.5; }
                button {
                  background: #fff; color: #4f46e5; border: none;
                  padding: 12px 22px; border-radius: 999px; font-weight: 700; cursor: pointer;
                }
                .grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 14px; }
                .tile { background: #fff; padding: 20px; border-radius: 22px; box-shadow: 0 8px 20px rgba(15,23,42,0.06); }
                .tile h3 { margin: 0 0 6px; }
                .tile p { margin: 0; color: #475569; font-size: 14px; }
            """.trimIndent(),
            js = """
                document.getElementById('ctaBtn')?.addEventListener('click', (e) => {
                  e.target.textContent = 'Ready!';
                  console.log('CTA clicked');
                });
            """.trimIndent()
        ),
        WebStarterTemplate(
            id = "canvas_spark",
            title = "Canvas Animation",
            subtitle = "Interactive HTML5 <canvas> tap particle burst",
            category = "Games",
            html = """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1.0">
                  <title>Canvas Tap</title>
                  <link rel="stylesheet" href="style.css">
                </head>
                <body>
                  <div class="hud">Tap anywhere to spawn particles</div>
                  <canvas id="stage"></canvas>
                  <script src="app.js"></script>
                </body>
                </html>
            """.trimIndent(),
            css = """
                html, body { margin: 0; height: 100%; overflow: hidden; background: #0f172a; font-family: system-ui, sans-serif; }
                canvas { display: block; width: 100vw; height: 100vh; }
                .hud {
                  position: fixed; top: 16px; left: 50%; transform: translateX(-50%);
                  background: rgba(255,255,255,0.12); color: #f8fafc;
                  padding: 8px 16px; border-radius: 999px; font-size: 13px; pointer-events: none;
                }
            """.trimIndent(),
            js = """
                const canvas = document.getElementById('stage');
                const ctx = canvas.getContext('2d');
                let dots = [];
                function resize() { canvas.width = window.innerWidth; canvas.height = window.innerHeight; }
                window.addEventListener('resize', resize);
                resize();

                function spawn(x, y) {
                  for (let i = 0; i < 16; i++) {
                    const a = Math.random() * Math.PI * 2;
                    const s = 1.5 + Math.random() * 4;
                    dots.push({ x, y, vx: Math.cos(a) * s, vy: Math.sin(a) * s, life: 1, hue: Math.random() * 360 });
                  }
                }
                canvas.addEventListener('pointerdown', (e) => spawn(e.clientX, e.clientY));
                spawn(canvas.width / 2, canvas.height / 2);

                function loop() {
                  ctx.fillStyle = 'rgba(15, 23, 42, 0.22)';
                  ctx.fillRect(0, 0, canvas.width, canvas.height);
                  dots = dots.filter(d => d.life > 0.03);
                  for (const d of dots) {
                    d.x += d.vx; d.y += d.vy; d.vy += 0.05; d.life *= 0.96;
                    ctx.beginPath();
                    ctx.arc(d.x, d.y, 4 * d.life + 1, 0, Math.PI * 2);
                    ctx.fillStyle = `hsla(${'$'}{d.hue}, 85%, 65%, ${'$'}{d.life})`;
                    ctx.fill();
                  }
                  requestAnimationFrame(loop);
                }
                loop();
            """.trimIndent()
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesPickerSheet(
    onDismiss: () -> Unit,
    onOpenInPlayground: (WebStarterTemplate) -> Unit,
    onCreateProject: (WebStarterTemplate) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accents = listOf(clay.periwinkle, clay.mint, clay.peach, clay.lilac)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("editor_templates_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Starter Templates", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                itemsIndexed(EditorTemplatesCatalog.templates, key = { _, t -> t.id }) { idx, tmpl ->
                    val pastel = accents[idx % accents.size]
                    ClayCard(
                        containerColor = pastel,
                        cornerRadius = 26.dp,
                        elevation = 5.dp,
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ClayIconBadge(
                                icon = Icons.Filled.Style,
                                containerColor = clay.surface,
                                size = 40.dp,
                                iconSize = 20.dp,
                                cornerRadius = 14.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tmpl.title, style = MaterialTheme.typography.titleMedium, color = clay.textPrimary)
                                Text(tmpl.subtitle, style = MaterialTheme.typography.bodySmall, color = clay.textPrimary.copy(alpha = 0.78f))
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ClayCapsuleButton(
                                onClick = { onOpenInPlayground(tmpl) },
                                containerColor = clay.surface,
                                contentColor = clay.textPrimary,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Playground", style = MaterialTheme.typography.labelMedium)
                            }
                            ClayCapsuleButton(
                                onClick = { onCreateProject(tmpl) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("New Project", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenProjectPickerSheet(
    projects: List<WebProjectEntity>,
    preferences: WebNestPreferences,
    onDismiss: () -> Unit,
    onSelectProject: (WebProjectEntity) -> Unit,
    onCreateNewProject: () -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val filtered = remember(projects, query) {
        val q = query.trim()
        if (q.isBlank()) projects
        else projects.filter { it.name.contains(q, true) || it.category.contains(q, true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("editor_open_project_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Open Project in Editor", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            if (projects.isNotEmpty()) {
                ClaySunkenTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Filter projects...",
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = clay.textSecondary, modifier = Modifier.size(18.dp))
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (filtered.isEmpty()) {
                SectionEmptyPlaceholder(
                    icon = Icons.Filled.FolderOpen,
                    message = if (projects.isEmpty()) "No projects yet. Create a new project or start a Playground." else "No matching projects.",
                    badgeColor = clay.sky
                )
                ClayCapsuleButton(
                    onClick = {
                        onDismiss()
                        onCreateNewProject()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create New Project", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(16.dp))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filtered, key = { it.id }) { proj ->
                        ClayCard(
                            cornerRadius = 22.dp,
                            elevation = 4.dp,
                            onClick = { onSelectProject(proj) },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ProjectAppIcon(
                                    project = proj,
                                    iconShape = preferences.iconShape,
                                    sizeDp = 42,
                                    showBadges = false
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = proj.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = clay.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${proj.fileCount} files • ${proj.entryHtmlPath}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = clay.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Filled.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewProjectFromEditorDialog(
    title: String = "New Project",
    confirmLabel: String = "Create & Edit",
    initialName: String = "",
    initialCategory: String = "Utilities",
    onDismiss: () -> Unit,
    onConfirm: (name: String, category: String) -> Unit
) {
    val clay = rememberClayPalette()
    var name by remember { mutableStateOf(initialName) }
    var category by remember { mutableStateOf(initialCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = clay.surface,
        shape = RoundedCornerShape(28.dp),
        title = { Text(title, color = clay.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ClaySunkenTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "Project Name (e.g. Studio App)",
                    cornerRadius = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("editor_new_project_name_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DefaultProjectCategories.filter { it != "All" }.forEach { cat ->
                        ClayCapsuleChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = cat
                        )
                    }
                }
            }
        },
        confirmButton = {
            ClayCapsuleButton(
                onClick = {
                    onConfirm(name.trim().ifBlank { "Untitled App" }, category)
                },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.testTag("editor_new_project_confirm_button")
            ) {
                Text(confirmLabel, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiPasteToEditorSheet(
    onDismiss: () -> Unit,
    onOpenInPlayground: (html: String, css: String, js: String) -> Unit,
    onCreateProjectAndEdit: (name: String, category: String, files: Map<String, String>) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var rawText by remember { mutableStateOf("") }
    var projectName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Utilities") }
    var hasParsed by remember { mutableStateOf(false) }
    val parsedBlocks = remember { mutableStateListOf<ParsedCodeBlock>() }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("ai_paste_editor_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Paste from AI", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            if (!hasParsed) {
                ClaySunkenTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = "Paste an AI response with ```html / ```css / ```js code blocks (or raw HTML)...",
                    singleLine = false,
                    minLines = 8,
                    maxLines = 15,
                    cornerRadius = 20.dp,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_paste_editor_input")
                )

                ClayCapsuleButton(
                    onClick = {
                        parsedBlocks.clear()
                        parsedBlocks.addAll(AiCodeParser.parseMarkdownResponse(rawText))
                        hasParsed = true
                    },
                    enabled = rawText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Detect Code Blocks", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Text(
                    text = "Detected files (${parsedBlocks.count { it.selected }} selected)",
                    style = MaterialTheme.typography.labelLarge,
                    color = clay.textSecondary
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp, max = 240.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(parsedBlocks, key = { _, b -> b.id }) { idx, block ->
                        ClayCard(
                            containerColor = clay.surface,
                            cornerRadius = 18.dp,
                            elevation = 3.dp,
                            contentPadding = PaddingValues(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = block.selected,
                                    onCheckedChange = { parsedBlocks[idx] = block.copy(selected = it) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    ClaySunkenTextField(
                                        value = block.suggestedFilename,
                                        onValueChange = { parsedBlocks[idx] = block.copy(suggestedFilename = it) },
                                        placeholder = "filename.ext",
                                        cornerRadius = 12.dp,
                                        textStyle = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "${block.language.uppercase()} • ${formatBytes(block.byteSize.toLong())}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = clay.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                ClaySunkenTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                    placeholder = "Project Name (if saving as project)",
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DefaultProjectCategories.filter { it != "All" }.forEach { cat ->
                        ClayCapsuleChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = cat
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayCapsuleButton(
                        onClick = {
                            val selected = parsedBlocks.filter { it.selected }
                            val html = selected.firstOrNull {
                                it.suggestedFilename.endsWith(".html", true) || it.suggestedFilename.endsWith(".htm", true)
                            }?.content ?: ""
                            val css = selected.filter { it.suggestedFilename.endsWith(".css", true) }
                                .joinToString("\n\n") { it.content }
                            val js = selected.filter {
                                it.suggestedFilename.endsWith(".js", true) || it.suggestedFilename.endsWith(".mjs", true)
                            }.joinToString("\n\n") { it.content }
                            onOpenInPlayground(html, css, js)
                        },
                        enabled = parsedBlocks.any { it.selected },
                        containerColor = clay.mint,
                        contentColor = clay.textPrimary,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Playground", style = MaterialTheme.typography.labelLarge)
                    }
                    ClayCapsuleButton(
                        onClick = {
                            val map = parsedBlocks
                                .filter { it.selected && it.suggestedFilename.isNotBlank() }
                                .associate { it.suggestedFilename.trim() to it.content }
                            onCreateProjectAndEdit(projectName.trim(), category, map)
                        },
                        enabled = parsedBlocks.any { it.selected && it.suggestedFilename.isNotBlank() },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Project & Edit", style = MaterialTheme.typography.labelLarge)
                    }
                }
                TextButton(onClick = { hasParsed = false }) {
                    Text("Re-paste raw text")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

enum class NewFileTemplateType(val label: String, val defaultFileName: String, val extension: String) {
    HTML("HTML5", "page.html", "html"),
    CSS("CSS", "styles.css", "css"),
    JS("JavaScript", "script.js", "js"),
    JSON("JSON", "data.json", "json"),
    OTHER("Other", "notes.md", "md")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewFileWithBoilerplateSheet(
    availableFolders: List<String>,
    htmlPages: List<String>,
    defaultEntryHtml: String,
    onDismiss: () -> Unit,
    onCreateFile: (relativePath: String, starterContent: String, linkIntoHtmlPath: String?) -> Unit
) {
    val clay = rememberClayPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(NewFileTemplateType.HTML) }
    var filename by remember { mutableStateOf(NewFileTemplateType.HTML.defaultFileName) }
    var selectedFolder by remember { mutableStateOf("") }
    var useStarterBoilerplate by remember { mutableStateOf(true) }
    var autoLinkEnabled by remember { mutableStateOf(true) }
    var targetHtml by remember { mutableStateOf(defaultEntryHtml.ifBlank { htmlPages.firstOrNull() ?: "" }) }

    val effectiveExt = filename.substringAfterLast('.', "").lowercase()
    val canAutoLink = (effectiveExt == "css" || effectiveExt == "js" || effectiveExt == "mjs") && htmlPages.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("editor_new_file_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New File", style = MaterialTheme.typography.headlineMedium, color = clay.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            Text("File Type & Starter", style = MaterialTheme.typography.labelLarge, color = clay.textSecondary)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NewFileTemplateType.entries.forEach { t ->
                    ClayCapsuleChip(
                        selected = selectedType == t,
                        onClick = {
                            selectedType = t
                            val stem = filename.substringBeforeLast('.', t.defaultFileName.substringBeforeLast('.'))
                                .ifBlank { t.defaultFileName.substringBeforeLast('.') }
                            filename = "$stem.${t.extension}"
                        },
                        label = t.label
                    )
                }
            }

            ClaySunkenTextField(
                value = filename,
                onValueChange = { filename = it },
                placeholder = "Filename (e.g. style.css or app.js)",
                cornerRadius = 16.dp,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_file_name_input")
            )

            if (availableFolders.size > 1) {
                Text("Folder", style = MaterialTheme.typography.labelLarge, color = clay.textSecondary)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableFolders.forEach { folder ->
                        ClayCapsuleChip(
                            selected = selectedFolder == folder,
                            onClick = { selectedFolder = folder },
                            label = if (folder.isBlank()) "/ (root)" else "/$folder"
                        )
                    }
                }
            }

            ClayCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Starter boilerplate", style = MaterialTheme.typography.titleSmall, color = clay.textPrimary)
                        Text("Pre-fill clean HTML5 / CSS / JS structure", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                    }
                    Switch(checked = useStarterBoilerplate, onCheckedChange = { useStarterBoilerplate = it })
                }

                if (canAutoLink) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = clay.divider)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-link into HTML",
                                style = MaterialTheme.typography.titleSmall,
                                color = clay.textPrimary
                            )
                            Text(
                                text = if (effectiveExt == "css") "Adds <link rel=\"stylesheet\"> to <head>" else "Adds <script src> before </body>",
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textSecondary
                            )
                        }
                        Switch(checked = autoLinkEnabled, onCheckedChange = { autoLinkEnabled = it })
                    }

                    if (autoLinkEnabled && htmlPages.size > 1) {
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            htmlPages.forEach { htmlPath ->
                                ClayCapsuleChip(
                                    selected = targetHtml == htmlPath,
                                    onClick = { targetHtml = htmlPath },
                                    label = htmlPath
                                )
                            }
                        }
                    }
                }
            }

            ClayCapsuleButton(
                onClick = {
                    val cleanName = filename.trim().trimStart('/')
                    if (cleanName.isNotBlank()) {
                        val rel = if (selectedFolder.isBlank()) cleanName else "$selectedFolder/$cleanName"
                        val baseTitle = cleanName.substringBeforeLast('.').ifBlank { "Document" }
                        val starter = if (useStarterBoilerplate) {
                            buildBoilerplateForExtension(effectiveExt, baseTitle)
                        } else {
                            ""
                        }
                        val linkTarget = if (canAutoLink && autoLinkEnabled && targetHtml.isNotBlank()) targetHtml else null
                        onCreateFile(rel, starter, linkTarget)
                    }
                },
                enabled = filename.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("confirm_create_new_file_button")
            ) {
                Icon(Icons.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Create & Open", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun buildBoilerplateForExtension(ext: String, baseName: String): String {
    return when (ext.lowercase()) {
        "html", "htm" -> """
            <!DOCTYPE html>
            <html lang="en">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1.0">
              <title>$baseName</title>
            </head>
            <body>
              <main>
                <h1>$baseName</h1>
              </main>
            </body>
            </html>
        """.trimIndent()
        "css" -> "/* $baseName.css */\n:root {\n  --accent: #5b6af0;\n}\n\nbody {\n  margin: 0;\n  font-family: system-ui, -apple-system, sans-serif;\n}\n"
        "js", "mjs" -> "// $baseName.js\ndocument.addEventListener('DOMContentLoaded', () => {\n  console.log('$baseName loaded');\n});\n"
        "json" -> "{\n  \"name\": \"$baseName\",\n  \"version\": \"1.0.0\"\n}\n"
        "svg" -> "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 120 120\">\n  <circle cx=\"60\" cy=\"60\" r=\"48\" fill=\"#5b6af0\" />\n</svg>\n"
        "md" -> "# $baseName\n\n"
        else -> ""
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectGlobalSearchSheet(
    projectId: String,
    fileManager: ProjectFileManager,
    onDismiss: () -> Unit,
    onJumpToMatch: (relativePath: String, lineNumber: Int) -> Unit,
    onReplaceAll: suspend (query: String, replacement: String, caseSensitive: Boolean) -> Result<ReplaceSummary>,
    onNotify: (String) -> Unit
) {
    val clay = rememberClayPalette()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var caseSensitive by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var matches by remember { mutableStateOf<List<GlobalSearchMatch>>(emptyList()) }

    LaunchedEffect(searchQuery, caseSensitive, projectId) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            matches = emptyList()
            isSearching = false
            return@LaunchedEffect
        }
        isSearching = true
        delay(180)
        matches = fileManager.searchAcrossProject(projectId, q, caseSensitive)
        isSearching = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = clay.background,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("editor_project_search_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Search & Replace in Project", style = MaterialTheme.typography.titleLarge, color = clay.textPrimary)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = clay.textSecondary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClaySunkenTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search all files...",
                    cornerRadius = 16.dp,
                    modifier = Modifier.weight(1f)
                )
                ClayCapsuleChip(
                    selected = caseSensitive,
                    onClick = { caseSensitive = !caseSensitive },
                    label = "Aa"
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ClaySunkenTextField(
                    value = replaceQuery,
                    onValueChange = { replaceQuery = it },
                    placeholder = "Replace across project...",
                    cornerRadius = 16.dp,
                    modifier = Modifier.weight(1f)
                )
                ClayCapsuleButton(
                    onClick = {
                        scope.launch {
                            val res = onReplaceAll(searchQuery, replaceQuery, caseSensitive)
                            res.onSuccess { summary ->
                                onNotify("Replaced ${summary.occurrencesReplaced} across ${summary.filesModified} files (snapshot saved)")
                                matches = fileManager.searchAcrossProject(projectId, searchQuery.trim(), caseSensitive)
                            }.onFailure { err ->
                                onNotify(err.message ?: "Replace failed")
                            }
                        }
                    },
                    enabled = searchQuery.isNotEmpty(),
                    containerColor = clay.peach,
                    contentColor = clay.textPrimary,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text("Replace All", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (isSearching) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("Searching project files...", style = MaterialTheme.typography.bodySmall, color = clay.textSecondary)
                }
            } else if (matches.isNotEmpty()) {
                Text(
                    text = "${matches.size} match(es)",
                    style = MaterialTheme.typography.labelMedium,
                    color = clay.textSecondary
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(matches, key = { "${it.relativePath}:${it.lineNumber}" }) { match ->
                        ClayCard(
                            cornerRadius = 18.dp,
                            elevation = 3.dp,
                            onClick = {
                                onJumpToMatch(match.relativePath, match.lineNumber)
                            },
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${match.relativePath}:${match.lineNumber}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = match.linePreview,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = clay.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else if (searchQuery.trim().length >= 2) {
                SectionEmptyPlaceholder(
                    icon = Icons.Filled.Search,
                    message = "No matches for \"$searchQuery\"",
                    badgeColor = clay.periwinkle
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
