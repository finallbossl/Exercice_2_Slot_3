package com.example.slot4

import android.text.Editable
import android.text.TextWatcher

class SimpleTextWatcher(
    private val onChanged: (CharSequence?) -> Unit
) : TextWatcher {
    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
        onChanged(s)
    }
    override fun afterTextChanged(s: Editable?) {}
}
