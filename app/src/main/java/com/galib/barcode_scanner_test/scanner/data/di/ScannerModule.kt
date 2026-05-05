package com.galib.barcode_scanner_test.scanner.data.di

import com.galib.barcode_scanner_test.scanner.data.BarcodeScannerReceiver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ScannerModule {

    @Provides
    @Singleton
    fun provideBarcodeScannerReceiver(): BarcodeScannerReceiver =
        BarcodeScannerReceiver()
}
