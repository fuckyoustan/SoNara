package io.github.aedev.flow.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.library.LibrarySection
import io.github.aedev.flow.ui.components.shared.FlowMaxContentWidth
import io.github.aedev.flow.ui.components.shared.FlowNavRow
import io.github.aedev.flow.ui.components.shared.flowRowGroupShape

internal fun LazyListScope.libraryOverview(
    groups: LibraryGroups,
    settings: List<LibrarySection>,
    notesCount: Int?,
    readyLabel: String?,
    onOpenRecap: () -> Unit,
    onDismissRecap: () -> Unit,
    onOpenSection: (LibrarySection) -> Unit,
    history: @Composable () -> Unit,
) {
    if (groups.showHistory) {
        item(key = LibrarySection.HISTORY.name) { history() }
    }
    if (groups.shortcuts.isNotEmpty()) {
        item(key = "shortcuts") {
            OverviewSection(stringResource(R.string.nav_library)) {
                ShortcutGrid(groups.shortcuts, onOpenSection)
            }
        }
    }
    item(key = "favorites") {
        OverviewSection(stringResource(R.string.liked)) {
            FlowNavRow(
                title = stringResource(R.string.recap_title),
                onClick = onOpenRecap,
                shape = flowRowGroupShape(0, groups.favorites.size + 1),
                leadingContent = { OverviewIcon(Icons.AutoMirrored.Outlined.TrendingUp) },
                supportingText = readyLabel?.let { stringResource(R.string.recap_ready_title, it) },
                trailingContent =
                    if (readyLabel == null) {
                        null
                    } else {
                        {
                            IconButton(onClick = onDismissRecap) {
                                Icon(Icons.Outlined.Close, stringResource(R.string.recap_ready_dismiss))
                            }
                        }
                    },
            )
            OverviewRows(groups.favorites, onOpenSection, precedingRows = 1)
        }
    }
    if (settings.isNotEmpty()) {
        item(key = "settings-data") {
            OverviewSection(stringResource(R.string.library_settings_data_header).replace("&amp;", "&")) {
                OverviewRows(settings, onOpenSection, notesCount = notesCount)
            }
        }
    }
}

@Composable
private fun OverviewSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.widthIn(max = FlowMaxContentWidth).fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(bottom = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
        content()
    }
}

@Composable
private fun OverviewIcon(icon: ImageVector) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
}

@Composable
private fun ShortcutGrid(
    sections: List<LibrarySection>,
    onOpenSection: (LibrarySection) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        sections.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { section ->
                    Surface(
                        onClick = { onOpenSection(section) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 70.dp).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OverviewIcon(section.icon)
                            Text(text = section.title, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun OverviewRows(
    sections: List<LibrarySection>,
    onOpenSection: (LibrarySection) -> Unit,
    precedingRows: Int = 0,
    notesCount: Int? = null,
) {
    sections.forEachIndexed { index, section ->
        val subtitle =
            if (section == LibrarySection.NOTES && notesCount != null && notesCount > 0) {
                pluralStringResource(R.plurals.notes_count, notesCount, notesCount)
            } else {
                null
            }
        FlowNavRow(
            title = section.title,
            supportingText = subtitle,
            leadingContent = { OverviewIcon(section.icon) },
            shape = flowRowGroupShape(index + precedingRows, sections.size + precedingRows),
            onClick = { onOpenSection(section) },
        )
    }
}
