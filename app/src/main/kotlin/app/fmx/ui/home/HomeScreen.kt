package app.fmx.ui.home

import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.mimeTypes
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import app.fmx.R
import app.fmx.tools.Catalog
import app.fmx.tools.FileKind
import app.fmx.tools.Tool
import app.fmx.ui.LinkInfo
import app.fmx.ui.kit.AudioIcon
import app.fmx.ui.kit.BurgerIcon
import app.fmx.ui.kit.FolderOpenIcon
import app.fmx.ui.kit.ImageIcon
import app.fmx.ui.kit.LinkIcon
import app.fmx.ui.kit.PhoneIcon
import app.fmx.ui.kit.WrenchIcon
import app.fmx.ui.kit.VideoIcon
import app.fmx.ui.kit.GearIcon
import app.fmx.ui.kit.IconAction
import app.fmx.ui.kit.MainButton
import app.fmx.ui.kit.SideButton
import app.fmx.ui.linkOf
import app.fmx.ui.theme.LocalPalette
import app.fmx.ui.theme.Sizes
import app.fmx.ui.theme.Type
import kotlinx.coroutines.launch

/**
 * The way in: pick files, choose a kind, and start a tool. A tile tapped
 * before files are picked starts the picker for that tool. The tool grid is
 * the desktop's, two across, so the app is recognisable at once.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    onPicked: (List<String>) -> Unit,
    onPickCancelled: () -> Unit,
    onTool: (Tool) -> Boolean,
    onSettings: () -> Unit = {},
    onLink: (LinkInfo) -> Unit = {},
    onNoLink: () -> Unit = {},
) {
    val context = LocalContext.current
    val p = LocalPalette.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            if (uris.isEmpty()) onPickCancelled() else onPicked(uris.map { it.toString() })
        }
    var kind by rememberSaveable { mutableIntStateOf(0) }
    val kinds = listOf(FileKind.Video, FileKind.Audio, FileKind.Picture)
    // Topics 0 to 2 filter by file kind; Devices and Utilities are their own
    // shelves, picked straight from what is ready.
    val tools =
        remember(kind) {
            when (kind) {
                3 -> Catalog.ready.filterIsInstance<Tool.ToDevice>().sortedBy { it.device.ordinal }
                4 ->
                    listOf(
                        Tool.Simple.Trim,
                        Tool.Simple.Split,
                        Tool.Simple.Speed,
                        Tool.Simple.Reverse,
                        Tool.Simple.Fade,
                        Tool.Simple.Repair,
                    ).filter { it in Catalog.ready }

                else -> Catalog.toolsFor(listOf(kinds[kind])).flatMap { it.tools }
            }
        }

    val drawer = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val pasteLink = {
        val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
        val text =
            clip
                ?.takeIf { it.itemCount > 0 }
                ?.getItemAt(0)
                ?.coerceToText(context)
                ?.toString()
        val info = linkOf(text)
        if (info == null) onNoLink() else onLink(info)
    }
    ModalNavigationDrawer(
        drawerState = drawer,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = p.sidebar) {
                TopicsDrawer(
                    kind = kind,
                    onKind = {
                        kind = it
                        scope.launch { drawer.close() }
                    },
                    onLink = {
                        scope.launch { drawer.close() }
                        pasteLink()
                    },
                    onSettings = {
                        scope.launch { drawer.close() }
                        onSettings()
                    },
                )
            }
        },
    ) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(p.panel)
                .dragAndDropTarget(
                    shouldStartDragAndDrop = { event ->
                        event.mimeTypes().any {
                            it.startsWith("video/") || it.startsWith("audio/") ||
                                it.startsWith("image/")
                        }
                    },
                    target =
                        remember {
                            object : DragAndDropTarget {
                                override fun onDrop(event: DragAndDropEvent): Boolean {
                                    val clip = event.toAndroidDragEvent().clipData ?: return false
                                    val uris = (0 until clip.itemCount).mapNotNull { clip.getItemAt(it).uri?.toString() }
                                    if (uris.isEmpty()) return false
                                    onPicked(uris)
                                    return true
                                }
                            }
                        },
                ).padding(horizontal = Sizes.edge),
        verticalArrangement = Arrangement.spacedBy(Sizes.gap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = Sizes.gap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
        ) {
            IconAction(label = R.string.menu, onClick = { scope.launch { drawer.open() } }, tint = p.text) { BurgerIcon() }
            Text(text = stringResource(R.string.app_name), color = p.text, fontSize = Type.heading, modifier = Modifier.weight(1f))
            IconAction(label = R.string.settings, onClick = onSettings, tint = p.text) { GearIcon() }
        }
        Text(text = stringResource(R.string.tagline), color = p.textWeak, fontSize = Type.small)
        MainButton(
            text = R.string.pick_files,
            onClick = { picker.launch(arrayOf("video/*", "audio/*", "image/*")) },
            icon = { FolderOpenIcon() },
        )
        SideButton(
            text = R.string.paste_link,
            onClick = pasteLink,
            modifier = Modifier.fillMaxWidth(),
            icon = { LinkIcon() },
        )
        // The burger drawer is the only topic selector; Home only names the current one.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Sizes.tight),
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides p.textWeak,
            ) {
                when (kind) {
                    1 -> AudioIcon()
                    2 -> ImageIcon()
                    3 -> PhoneIcon()
                    4 -> WrenchIcon()
                    else -> VideoIcon()
                }
            }
            Text(
                text = stringResource(listOf(R.string.video, R.string.audio, R.string.image, R.string.devices, R.string.utilities)[kind]),
                color = p.textWeak,
                fontSize = Type.small,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = Sizes.maxContent / 4),
            verticalArrangement = Arrangement.spacedBy(Sizes.gap),
            horizontalArrangement = Arrangement.spacedBy(Sizes.gap),
            modifier = Modifier.weight(1f),
        ) {
            items(tools) { tool ->
                ToolCard(
                    tool = tool,
                    onClick = { if (onTool(tool)) picker.launch(mimeTypesFor(tool)) },
                )
            }
        }
    }
    }
}
