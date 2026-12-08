package com.galeri.app

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

object Photos {
    fun load(ctx: Context): List<Uri> {
        val out = ArrayList<Uri>()
        val base = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        ctx.contentResolver.query(
            base,
            arrayOf(MediaStore.Images.Media._ID),
            null, null,
            MediaStore.Images.Media.DATE_ADDED + " DESC"
        )?.use { c ->
            val i = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (c.moveToNext()) out.add(ContentUris.withAppendedId(base, c.getLong(i)))
        }
        return out
    }
}
