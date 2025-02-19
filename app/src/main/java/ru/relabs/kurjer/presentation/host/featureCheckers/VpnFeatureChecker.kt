package ru.relabs.kurjer.presentation.host.featureCheckers

import android.app.Activity
import ru.relabs.kurjer.R
import ru.relabs.kurjer.utils.NetworkHelper
import ru.relabs.kurjer.utils.extensions.showDialog
import timber.log.Timber

class VpnFeatureChecker(a: Activity) : FeatureChecker(a) {
    private var requestShowed = false

    override fun isFeatureEnabled(): Boolean {
        Timber.tag("zxc").d("NetworkHelper.isVpnActive(activity) = ${NetworkHelper.isVpnActive(activity)}")
        return !NetworkHelper.isVpnActive(activity)
    }

    override fun requestFeature() {
        if (requestShowed) return
        requestShowed = true
        activity?.showDialog(
            R.string.vpn_turn_off_warning,
            R.string.ok to {
                requestShowed = false
                if (!isFeatureEnabled()) {
                    requestFeature()
                }
            }
        )
    }
}
