package com.qiu.findit.ui

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.qiu.findit.R
import com.qiu.findit.databinding.ItemRowBinding
import com.qiu.findit.model.Item
import com.qiu.findit.util.ImageUtil

class ItemAdapter(private val onClick: (Item) -> Unit) :
    ListAdapter<Item, ItemAdapter.VH>(DIFF) {

    class VH(val b: ItemRowBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemRowBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(h: VH, position: Int) {
        val item = getItem(position)
        h.b.title.text = item.title
        val ago = DateUtils.getRelativeTimeSpanString(item.createdAt)
        h.b.meta.text = listOf(item.category, item.place, ago).filter { it.isNotBlank() }.joinToString("  •  ")
        h.b.type.text = if (item.type == Item.TYPE_FOUND) "FOUND" else "LOST"
        h.b.type.setBackgroundResource(MainActivity.typeColor(item))
        h.b.resolved.visibility = if (item.resolved) View.VISIBLE else View.GONE
        val bmp = ImageUtil.fromBase64(item.photo)
        if (bmp != null) h.b.photo.setImageBitmap(bmp) else h.b.photo.setImageResource(R.drawable.ic_camera)
        h.b.root.setOnClickListener { onClick(item) }
    }

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Item>() {
            override fun areItemsTheSame(a: Item, b: Item) = a.id == b.id
            override fun areContentsTheSame(a: Item, b: Item) = a == b
        }
    }
}
