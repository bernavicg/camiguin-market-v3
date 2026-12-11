package com.camiguinmarket.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.camiguinmarket.data.AuthStage
import com.camiguinmarket.data.Municipality
import com.camiguinmarket.data.media.PhotoStore
import com.camiguinmarket.ui.auth.AuthScreen
import com.camiguinmarket.ui.components.ListingDetailDialog
import com.camiguinmarket.ui.components.PostListingDialog
import com.camiguinmarket.ui.components.StorefrontDialog
import com.camiguinmarket.ui.messages.MessagesScreen
import com.camiguinmarket.ui.screens.CategoryScreen
import com.camiguinmarket.ui.screens.HomeScreen
import com.camiguinmarket.ui.screens.MyStoreScreen
import com.camiguinmarket.ui.screens.ProfileScreen
import com.camiguinmarket.ui.screens.StoresScreen
import com.camiguinmarket.ui.theme.IslandDeep
import com.camiguinmarket.ui.theme.IslandLagoon
import com.camiguinmarket.ui.theme.IslandSand
import com.camiguinmarket.ui.theme.IslandTeal
import com.camiguinmarket.ui.theme.Slate500
import com.camiguinmarket.ui.theme.White
import kotlinx.coroutines.delay

@Composable
fun CamiguinMarketApp(viewModel: MarketViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            viewModel.tick()
        }
    }

    LaunchedEffect(state.message) {
        val message = state.message
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessage()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (state.authStage) {
            AuthStage.LOADING -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = IslandTeal)
            }

            AuthStage.SIGNED_OUT, AuthStage.NEEDS_VERIFICATION -> AuthScreen(
                stage = state.authStage,
                accountEmail = state.accountEmail,
                busy = state.busy,
                onSignIn = viewModel::signIn,
                onRegister = viewModel::register,
                onResetPassword = viewModel::resetPassword,
                onResendVerification = viewModel::resendVerification,
                onRefreshVerification = viewModel::refreshVerification,
                onSignOut = viewModel::signOut,
            )

            AuthStage.READY -> Scaffold(
                containerColor = IslandSand,
                topBar = {
                    MarketTopBar(
                        municipality = state.municipality,
                        onSelectMunicipality = viewModel::selectMunicipality,
                    )
                },
                bottomBar = {
                    MarketBottomBar(
                        currentTab = state.tab,
                        unread = state.unreadTotal,
                        onSelectTab = viewModel::selectTab,
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (state.tab) {
                        MarketTab.HOME -> HomeScreen(
                            state = state,
                            onOpenListing = viewModel::openListing,
                            onToggleFavorite = viewModel::toggleFavorite,
                            onSelectCategory = { category ->
                                viewModel.selectCategory(category)
                                viewModel.selectTab(MarketTab.CATEGORIES)
                            },
                            onOpenStore = viewModel::openStore,
                            onOpenPost = viewModel::openPostSheet,
                            onQueryChange = viewModel::updateHomeQuery,
                            onHideExpiredChange = viewModel::setHideExpired,
                            onSeeAllCategories = {
                                viewModel.selectCategory(null)
                                viewModel.selectTab(MarketTab.CATEGORIES)
                            },
                        )

                        MarketTab.CATEGORIES -> CategoryScreen(
                            state = state,
                            onSelectCategory = viewModel::selectCategory,
                            onSelectSort = viewModel::setSort,
                            onOpenListing = viewModel::openListing,
                            onToggleFavorite = viewModel::toggleFavorite,
                        )

                        MarketTab.STORES -> StoresScreen(
                            state = state,
                            onOpenStore = viewModel::openStore,
                        )

                        MarketTab.MESSAGES -> MessagesScreen(
                            state = state,
                            onOpenConversation = viewModel::selectConversation,
                            onCloseConversation = viewModel::closeConversation,
                            onSend = viewModel::sendMessage,
                        )

                        MarketTab.MY_LISTINGS -> MyStoreScreen(
                            state = state,
                            onOpenPost = viewModel::openPostSheet,
                            onMarkSold = viewModel::markSold,
                            onRenew = viewModel::renewListing,
                            onDelete = viewModel::deleteListing,
                            onOpenListing = viewModel::openListing,
                        )

                        MarketTab.PROFILE -> ProfileScreen(
                            state = state,
                            onSaveProfile = viewModel::saveProfile,
                            onHideExpiredChange = viewModel::setHideExpired,
                            onResetDemo = viewModel::resetFilters,
                            onOpenListing = viewModel::openListing,
                            onToggleFavorite = viewModel::toggleFavorite,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
        )
    }

    if (state.authStage != AuthStage.READY) return

    val selectedListing = state.selectedListing
    if (selectedListing != null) {
        ListingDetailDialog(
            listing = selectedListing,
            nowMillis = state.nowMillis,
            isFavorite = selectedListing.id in state.favorites,
            chats = state.chats[selectedListing.id].orEmpty(),
            onClose = viewModel::closeListing,
            onToggleFavorite = { viewModel.toggleFavorite(selectedListing.id) },
            onSendMessage = viewModel::sendMessage,
            onOpenStore = {
                viewModel.closeListing()
                viewModel.openStore(selectedListing.storeId)
            },
        )
    }

    val selectedStore = state.selectedStore
    if (selectedStore != null) {
        StorefrontDialog(
            store = selectedStore,
            listings = state.listings.filter { it.storeId == selectedStore.id && !it.sold },
            nowMillis = state.nowMillis,
            favorites = state.favorites,
            onClose = viewModel::closeStore,
            onOpenListing = { listingId ->
                viewModel.closeStore()
                viewModel.openListing(listingId)
            },
            onToggleFavorite = viewModel::toggleFavorite,
        )
    }

    val myStore = state.myStore
    if (state.showPostSheet && myStore != null) {
        PostListingDialog(
            store = myStore,
            photos = state.draftPhotos,
            uploading = state.uploadingPhotos,
            maxPhotos = PhotoStore.maxPhotos,
            uploadEnabled = PhotoStore.isConfigured,
            onAddPhotos = viewModel::addDraftPhotos,
            onRemovePhoto = viewModel::removeDraftPhoto,
            onDismiss = viewModel::closePostSheet,
            onPublish = viewModel::publishListing,
        )
    }
}

@Composable
private fun MarketTopBar(
    municipality: Municipality,
    onSelectMunicipality: (Municipality) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(color = IslandDeep) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Camiguin Market",
                    style = MaterialTheme.typography.titleLarge,
                    color = White,
                )
                Text(
                    text = "Fresh harvests, island deals",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF99F6E4),
                )
            }

            Box {
                Surface(
                    color = Color(0x33FFFFFF),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.clickable { expanded = true },
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "\uD83D\uDCCD ${municipality.label}",
                            style = MaterialTheme.typography.labelLarge,
                            color = White,
                        )
                        Icon(
                            imageVector = Icons.Filled.ArrowDropDown,
                            contentDescription = "Select municipality",
                            tint = Color(0xFFCCFBF1),
                        )
                    }
                }
                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                ) {
                    Municipality.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                expanded = false
                                onSelectMunicipality(option)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketBottomBar(
    currentTab: MarketTab,
    unread: Int,
    onSelectTab: (MarketTab) -> Unit,
) {
    NavigationBar(containerColor = White) {
        bottomTabs().forEach { (tab, icon) ->
            NavigationBarItem(
                selected = currentTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (tab == MarketTab.MESSAGES && unread > 0) {
                        BadgedBox(badge = { Badge { Text(unread.toString()) } }) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = tab.label,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = IslandTeal,
                    selectedTextColor = IslandTeal,
                    indicatorColor = IslandLagoon,
                    unselectedIconColor = Slate500,
                    unselectedTextColor = Slate500,
                ),
            )
        }
    }
}

private fun bottomTabs(): List<Pair<MarketTab, ImageVector>> = listOf(
    MarketTab.HOME to Icons.Filled.Home,
    MarketTab.CATEGORIES to Icons.Filled.Search,
    MarketTab.STORES to Icons.Filled.ShoppingCart,
    MarketTab.MESSAGES to Icons.Filled.Email,
    MarketTab.MY_LISTINGS to Icons.AutoMirrored.Filled.List,
    MarketTab.PROFILE to Icons.Filled.Person,
)
