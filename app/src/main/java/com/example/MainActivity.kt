package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.applyAndroidLocale
import com.example.ui.i18n.stringsForLanguage
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ChatRepository
import com.example.data.firebase.FirestoreSyncRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOutFromFirebase
import com.example.ui.chat.ChatScreen
import com.example.ui.chat.ChatViewModel
import com.example.ui.theme.AppSkinTheme
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    AppContextProvider.init(this)
    try {
      if (FirebaseApp.getApps(this).isEmpty()) {
        FirebaseApp.initializeApp(this)
      }
    } catch (_: Exception) {
      // Safe fallback in unit test environments without google-services processing
    }
    enableEdgeToEdge()
    setContent {
      AppContent()
    }
  }
}

@Composable
fun AppContent() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val firebaseAuth: FirebaseAuth? = remember {
    try {
      Firebase.auth
    } catch (_: Exception) {
      null
    }
  }

  var currentUser by remember { mutableStateOf<FirebaseUser?>(firebaseAuth?.currentUser) }
  var authSessionNonce by remember { mutableIntStateOf(0) }

  DisposableEffect(firebaseAuth) {
    if (firebaseAuth == null) {
      onDispose {}
    } else {
      val listener = FirebaseAuth.AuthStateListener { auth ->
        val nextUser = auth.currentUser
        if (nextUser == null && currentUser != null) {
          authSessionNonce++
        }
        currentUser = nextUser
      }
      firebaseAuth.addAuthStateListener(listener)
      onDispose {
        firebaseAuth.removeAuthStateListener(listener)
      }
    }
  }

  LaunchedEffect(firebaseAuth) {
    if (firebaseAuth != null && firebaseAuth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = firebaseAuth.currentUser },
        onUnauthenticated = {},
        scope = scope
      )
    }
  }

  val signedInUser = currentUser
  val uid = signedInUser?.uid?.trim().orEmpty()

  if (signedInUser == null || uid.isBlank()) {
    val prefs = remember(context) {
      runCatching { context.getSharedPreferences("eddie_prefs", Context.MODE_PRIVATE) }.getOrNull()
    }
    val guestSkin = remember(prefs) {
      AppSkinTheme.fromId(prefs?.getString("app_skin_theme", "slate") ?: "slate")
    }
    val guestLanguage = remember(prefs) {
      AppLanguage.fromCode(
        prefs?.getString("app_language", null) ?: AppLanguage.defaultFromDevice().code
      )
    }
    val guestStrings = remember(guestLanguage) {
      stringsForLanguage(guestLanguage)
    }
    val layoutDirection = if (guestLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    LaunchedEffect(guestLanguage) {
      applyAndroidLocale(context, guestLanguage)
    }

    CompositionLocalProvider(
      LocalAppLanguage provides guestLanguage,
      LocalAppStrings provides guestStrings,
      LocalLayoutDirection provides layoutDirection
    ) {
      MyApplicationTheme(skinTheme = guestSkin) {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          AuthScreen(
            onAuthSuccess = {
              currentUser = firebaseAuth?.currentUser
            }
          )
        }
      }
    }
  } else {
    val sessionKey = "${uid}_$authSessionNonce"
    key(sessionKey) {
      val viewModel: ChatViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) {
              "APPLICATION_KEY missing from CreationExtras"
            }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            val syncRepo = FirestoreSyncRepository(db)
            val email = signedInUser.email.orEmpty()
            val displayName = signedInUser.displayName
              ?: email.substringBefore("@").ifBlank { "User" }
            ChatViewModel(
              repository = ChatRepository(),
              firestoreSync = syncRepo,
              authenticatedUid = uid,
              authenticatedEmail = email,
              authenticatedDisplayName = displayName,
              authenticatedPhotoUrl = signedInUser.photoUrl?.toString()
            )
          }
        }
      )
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      val currentSkin = AppSkinTheme.fromId(uiState.appSkinThemeId)
      val currentLanguage = remember(uiState.appLanguageCode) {
        AppLanguage.fromCode(uiState.appLanguageCode)
      }
      val currentStrings = remember(currentLanguage) {
        stringsForLanguage(currentLanguage)
      }
      val layoutDirection = if (currentLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

      LaunchedEffect(currentLanguage) {
        applyAndroidLocale(context, currentLanguage)
      }

      CompositionLocalProvider(
        LocalAppLanguage provides currentLanguage,
        LocalAppStrings provides currentStrings,
        LocalLayoutDirection provides layoutDirection
      ) {
        MyApplicationTheme(skinTheme = currentSkin) {
          Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
          ) {
            ChatScreen(
              viewModel = viewModel,
              onSignOut = {
                signOutFromFirebase(
                  credentialManager = credentialManager,
                  scope = scope,
                  onBeforeSignOut = { viewModel.prepareSignOut() },
                  onSignOutComplete = {
                    authSessionNonce++
                    currentUser = null
                  }
                )
              }
            )
          }
        }
      }
    }
  }
}
