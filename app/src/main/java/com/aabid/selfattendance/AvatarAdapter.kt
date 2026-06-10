package com.aabid.selfattendance

import android.content.res.Resources
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView

class AvatarAdapter(
    private val avatarList: List<Int>,
    private val onItemClick: (Int) -> Unit
) : RecyclerView.Adapter<AvatarAdapter.AvatarViewHolder>() {

    class AvatarViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imageView: ImageView = view.findViewById(R.id.iv_avatar)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AvatarViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_avatar, parent, false)
        return AvatarViewHolder(view)
    }

    override fun onBindViewHolder(holder: AvatarViewHolder, position: Int) {
        val avatarResId = avatarList[position]

        try {
            // Agar drawable exist karta hai to set karo
            holder.imageView.setImageResource(avatarResId)

            // Click listener sirf valid drawable ke liye
            holder.itemView.setOnClickListener {
                try {
                    holder.itemView.context.resources.getResourceEntryName(avatarResId)
                    onItemClick(avatarResId)
                } catch (e: Resources.NotFoundException) {
                    // Agar resource missing hai → ignore
                }
            }
        } catch (e: Resources.NotFoundException) {
            // Agar drawable hi nahi mila → ignore
        }
    }

    override fun getItemCount(): Int = avatarList.size
}
