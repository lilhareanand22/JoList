package com.example.jotlist.ui.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.jotlist.R
import com.example.jotlist.domain.Note

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesScreen(viewModel: NotesViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val noteDeletedMessage = stringResource(R.string.note_deleted)

    LaunchedEffect(Unit) {
        viewModel.noteDeleted.collect {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(noteDeletedMessage)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = viewModel::onAddClick) {
                Icon(painterResource(R.drawable.ic_add), stringResource(R.string.add_note))
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator()
                uiState.notes.isEmpty() -> Text(stringResource(R.string.no_notes_yet))
                else -> NoteList(
                    notes = uiState.notes,
                    onEdit = viewModel::onEditClick,
                    onDelete = viewModel::onDeleteClick
                )
            }
        }
    }

    uiState.editingNote?.let { note ->
        NoteDialog(
            note = note,
            onSave = viewModel::onSaveClick,
            onDismiss = viewModel::onDismissDialog
        )
    }
}

@Composable
private fun NoteList(notes: List<Note>, onEdit: (Note) -> Unit, onDelete: (Note) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(notes, key = { it.id }) { note ->
            ListItem(
                supportingContent = { Text(note.description) },
                trailingContent = {
                    IconButton(onClick = { onDelete(note) }) {
                        Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.delete_note))
                    }
                },
                modifier = Modifier.clickable { onEdit(note) }
            ) {
                Text(note.title)
            }
        }
    }
}
