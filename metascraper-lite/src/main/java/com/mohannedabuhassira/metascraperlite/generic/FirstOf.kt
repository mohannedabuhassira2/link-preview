package com.mohannedabuhassira.metascraperlite.generic

/** metascraper `findRule`: the first step whose value [clean] keeps. */
internal fun firstOf(vararg steps: () -> String?, clean: (String) -> String?): String? =
    steps.firstNotNullOfOrNull { step ->
        step()?.let(clean)
    }
