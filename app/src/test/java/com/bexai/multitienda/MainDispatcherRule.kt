package com.bexai.multitienda

import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * MainDispatcherRule mínima: solo sirve como marco de prueba JUnit.
 * Si LoginViewModelTest no necesita manipular el dispatcher principal,
 * esta regla puede quedar como placeholder.
 */
class MainDispatcherRule : TestWatcher() {

    override fun starting(description: Description) {
        // Placeholder: no se manipula Dispatchers.Main aquí
        // LoginViewModelTest usa Robolectric con @Config(sdk=34)
    }

    override fun finished(description: Description) {
        // Placeholder: restauración pendiente si es necesario
    }
}