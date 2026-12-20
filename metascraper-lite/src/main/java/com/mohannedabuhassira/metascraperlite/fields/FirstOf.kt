package com.mohannedabuhassira.metascraperlite.fields

/** The first step whose value [clean] keeps. */
internal fun firstOf(vararg steps: () -> String?, clean: (String) -> String?): String? =
    steps.firstNotNullOfOrNull { step ->
        step()?.let(clean)
    }
