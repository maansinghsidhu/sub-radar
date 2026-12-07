package io.appfactory.subradar.platform

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * FOSS-flavor EntitlementRepository delegating strictly to [LocalPreviewEntitlementRepository]
 * with zero Google Play Billing or proprietary SDK dependencies.
 */
class PlatformEntitlementRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository by LocalPreviewEntitlementRepository(context, scope)
