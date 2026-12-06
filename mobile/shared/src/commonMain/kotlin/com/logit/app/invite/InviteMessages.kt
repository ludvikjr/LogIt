package com.logit.app.invite

/** UI texts of the client onboarding (Figma 144:9803 – 144:10044; derived states per 001 research R12). */
object InviteMessages {
    /** The health data a client gives (002 FR-013a). */
    const val CLIENT_HEALTH_DATA = "height, weight and workout check-ins"
    const val DATE_OF_BIRTH_REQUIRED = "Enter your date of birth."
    const val DATE_OF_BIRTH_INVALID = "Enter a valid date of birth."
    const val TOO_YOUNG = "You must be at least 15 years old to use LogIt."
    const val HEIGHT_INVALID = "Enter your height between 100 and 250 cm."
    const val WEIGHT_INVALID = "Enter your weight between 30 and 300 kg."
    const val PHONE_INVALID = "Enter the number with the country code, e.g. +420 601 234 567."
    const val LINK_CHECK_FAILED = "Can't check your invite. Check your connection and try again."

    fun linkTitle(state: String) = when (state) {
        LinkState.USED -> "Your account is already active"
        else -> "This link is no longer valid"
    }

    fun linkText(state: String) = when (state) {
        LinkState.USED -> "This invite was already accepted. Log in with your email and password."
        LinkState.REPLACED -> "Your coach sent you a newer invite. Open the link from the latest email."
        else -> "This invite link doesn't work. Open the link from the latest email from your coach."
    }

    fun expired(coachFirstName: String) =
        "Your invite has expired. Ask ${coachFirstName.ifBlank { "your coach" }} to send you a new link."
}
