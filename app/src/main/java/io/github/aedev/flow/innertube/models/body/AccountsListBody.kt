package io.github.aedev.flow.innertube.models.body

import io.github.aedev.flow.innertube.models.Context
import kotlinx.serialization.Serializable

/**
 * Body of `account/accounts_list`, the endpoint that enumerates the channels of the signed-in
 * Google account. Method ported from Metrolist (innertubex); GPL-3.0.
 */
@Serializable
data class AccountsListBody(
    val context: Context,
    val requestType: String,
    val callCircumstance: String,
)
