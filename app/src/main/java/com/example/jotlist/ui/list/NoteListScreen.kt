package com.example.jotlist.ui.list

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.jotlist.R
import com.example.jotlist.domain.model.Note
import com.example.jotlist.ui.theme.JotListTheme

/** The note list connected to its ViewModel. */
@Composable
fun NoteListScreen(
    onAddNote: () -> Unit,
    onEditNote: (id: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NoteListViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val deleteFailedMessage = stringResource(R.string.delete_note_failed)
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(viewModel, lifecycleOwner, deleteFailedMessage) {
        // Waits while the app is in the background, so the message is not missed.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.deleteFailures.collect { snackbarHostState.showSnackbar(deleteFailedMessage) }
        }
    }

    NoteListScreen(
        uiState = uiState,
        onAddNote = onAddNote,
        onEditNote = onEditNote,
        onDeleteNote = viewModel::deleteNote,
        onRetry = viewModel::retry,
        modifier = modifier,
        snackbarHostState = snackbarHostState
    )
}

/** [onDeleteNote] is called only after the user confirms. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteListScreen(
    uiState: NoteListUiState,
    onAddNote: () -> Unit,
    onEditNote: (id: Long) -> Unit,
    onDeleteNote: (id: Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    // Saved, so the question is still open after the screen rotates.
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddNote) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.add_note)
                )
            }
        }
    ) { innerPadding ->
        when (uiState) {
            NoteListUiState.Loading -> CenteredBox(innerPadding) { CircularProgressIndicator() }

            NoteListUiState.Empty -> CenteredBox(innerPadding) {
                Text(
                    text = stringResource(R.string.no_notes_yet),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            NoteListUiState.Error -> CenteredBox(innerPadding) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.load_notes_failed),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Button(onClick = onRetry) { Text(stringResource(R.string.try_again)) }
                }
            }

            is NoteListUiState.Content -> NoteList(
                notes = uiState.notes,
                onEditNote = onEditNote,
                onDeleteNote = { pendingDeleteId = it },
                contentPadding = innerPadding
            )
        }
    }

    pendingDeleteId?.let { id ->
        DeleteNoteDialog(
            onConfirm = {
                pendingDeleteId = null
                onDeleteNote(id)
            },
            onDismiss = { pendingDeleteId = null }
        )
    }
}

@Composable
private fun DeleteNoteDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_note_question)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun CenteredBox(contentPadding: PaddingValues, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun NoteList(
    notes: List<Note>,
    onEditNote: (id: Long) -> Unit,
    onDeleteNote: (id: Long) -> Unit,
    contentPadding: PaddingValues
) {
    val listState = rememberLazyListState()

    // The list keeps its place when rows change, which would leave a note that was just added or
    // updated hidden above the top row. Saved, so that rotating does not scroll.
    val newestChange = notes.first().updatedAt
    var lastSeenChange by rememberSaveable { mutableLongStateOf(newestChange) }
    LaunchedEffect(newestChange) {
        if (newestChange > lastSeenChange) listState.scrollToItem(0)
        lastSeenChange = newestChange
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding(),
            // Leaves room to scroll the last note clear of the Add button.
            bottom = contentPadding.calculateBottomPadding() + 88.dp
        )
    ) {
        items(notes, key = { it.id }) { note ->
            NoteRow(
                note = note,
                onEdit = { onEditNote(note.id) },
                onDelete = { onDeleteNote(note.id) }
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun NoteRow(note: Note, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (note.description.isNotBlank()) {
                Text(
                    text = note.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onEdit) {
            Icon(
                painter = painterResource(R.drawable.ic_edit),
                contentDescription = stringResource(R.string.edit_note_named, note.title)
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = stringResource(R.string.delete_note_named, note.title)
            )
        }
    }
}

@Preview
@Composable
private fun NoteListScreenPreview() {
    JotListTheme {
        NoteListScreen(
            uiState = NoteListUiState.Content(
                listOf(
                    Note(2, "Shopping list", "Milk, bread, eggs", 2),
                    Note(1, "Call the bank", "", 1)
                )
            ),
            onAddNote = {},
            onEditNote = {},
            onDeleteNote = {},
            onRetry = {}
        )
    }
}
