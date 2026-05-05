package com.galib.barcode_scanner_test

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.galib.barcode_scanner_test.databinding.ItemScanBinding

class ScanAdapter : RecyclerView.Adapter<ScanAdapter.ViewHolder>() {

    private val items = mutableListOf<ScanResult>()

    fun addScan(result: ScanResult) {
        val existingIndex = items.indexOfFirst { it.barcode == result.barcode }
        if (existingIndex != -1) {
            val existing = items[existingIndex]
            items[existingIndex] = existing.copy(scanCount = existing.scanCount + 1)
            notifyItemChanged(existingIndex)
        } else {
            items.add(0, result)
            notifyItemInserted(0)
        }
    }

    fun clear() {
        val size = items.size
        items.clear()
        notifyItemRangeRemoved(0, size)
    }

    fun totalCount(): Int = items.sumOf { it.scanCount }
    fun uniqueCount(): Int = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemScanBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class ViewHolder(private val binding: ItemScanBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(scan: ScanResult) {
            binding.textBarcode.text = scan.barcode
            binding.textTime.text = scan.formattedTime()
            binding.textSource.text = when (scan.source) {
                ScanSource.KEYBOARD_WEDGE -> "⌨ Keyboard"
                ScanSource.BROADCAST -> "📡 Broadcast"
            }
            binding.textCount.text = if (scan.scanCount > 1) "×${scan.scanCount}" else ""
        }
    }
}
