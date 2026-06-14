package com.nearlink.features.security.viewmodel

import androidx.lifecycle.ViewModel
import com.nearlink.core.utils.SecurityUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SecurityViewModel @Inject constructor(
    val securityUtils: SecurityUtils
) : ViewModel()
