package com.example.jotlist.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.jotlist.ui.editor.NoteEditorScreen
import com.example.jotlist.ui.editor.NoteEditorViewModel.Companion.NOTE_ID_ARG
import com.example.jotlist.ui.editor.NoteEditorViewModel.Companion.NO_NOTE_ID
import com.example.jotlist.ui.list.NoteListScreen

private const val NOTES_ROUTE = "notes"
private const val EDITOR_ROUTE = "editor"

@Composable
fun JotListNavHost(modifier: Modifier = Modifier) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = NOTES_ROUTE,
        modifier = modifier
    ) {
        composable(NOTES_ROUTE) {
            // launchSingleTop stops a double tap from opening the editor twice.
            NoteListScreen(
                onAddNote = { navController.navigate(EDITOR_ROUTE) { launchSingleTop = true } },
                onEditNote = { id ->
                    navController.navigate("$EDITOR_ROUTE?$NOTE_ID_ARG=$id") {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = "$EDITOR_ROUTE?$NOTE_ID_ARG={$NOTE_ID_ARG}",
            arguments = listOf(
                navArgument(NOTE_ID_ARG) {
                    type = NavType.LongType
                    defaultValue = NO_NOTE_ID
                }
            )
        ) {
            NoteEditorScreen(
                // Names the list, so that a double tap on Back cannot close the list as well.
                onClose = { navController.popBackStack(NOTES_ROUTE, inclusive = false) }
            )
        }
    }
}
