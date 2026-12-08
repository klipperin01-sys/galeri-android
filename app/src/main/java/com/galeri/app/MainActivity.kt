package com.galeri.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.LruCache
import android.util.Size
import android.view.View
import android.view.ViewGroup
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private var photos: List<Uri> = emptyList()
    private lateinit var grid: GridView
    private lateinit var info: TextView
    private val pool = Executors.newFixedThreadPool(4)
    private val cache = LruCache<Uri, Bitmap>(200)

    private fun perm() = if (Build.VERSION.SDK_INT >= 33)
        Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun granted() = checkSelfPermission(perm()) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.BLACK
        window.navigationBarColor = Color.BLACK
        val cell = resources.displayMetrics.widthPixels / 3

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.BLACK)

        val title = TextView(this)
        title.text = "Galeri"
        title.textSize = 32f
        title.typeface = Typeface.SERIF
        title.setTextColor(Color.WHITE)
        title.setPadding(32, 24, 32, 4)

        info = TextView(this)
        info.setTextColor(0xFFAAAAAA.toInt())
        info.setPadding(32, 0, 32, 16)
        info.text = "Izinkan akses foto agar galeri tampil."

        grid = GridView(this)
        grid.numColumns = 3
        grid.horizontalSpacing = 4
        grid.verticalSpacing = 4
        grid.stretchMode = GridView.STRETCH_COLUMN_WIDTH
        grid.adapter = object : BaseAdapter() {
            override fun getCount() = photos.size
            override fun getItem(position: Int) = photos[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val iv = (convertView as? ImageView) ?: ImageView(this@MainActivity).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    setBackgroundColor(0xFF222222.toInt())
                }
                iv.layoutParams = AbsListView.LayoutParams(cell, cell)
                val u = photos[position]
                iv.tag = u
                val hit = cache.get(u)
                if (hit != null) {
                    iv.setImageBitmap(hit)
                } else {
                    iv.setImageBitmap(null)
                    pool.execute {
                        val b = try {
                            contentResolver.loadThumbnail(u, Size(300, 300), null)
                        } catch (e: Exception) { null }
                        if (b != null) {
                            cache.put(u, b)
                            runOnUiThread { if (iv.tag == u) iv.setImageBitmap(b) }
                        }
                    }
                }
                return iv
            }
        }
        grid.setOnItemClickListener { _, _, position, _ ->
            startActivity(Intent(this, ViewerActivity::class.java).setData(photos[position]))
        }

        root.addView(title)
        root.addView(info)
        root.addView(grid, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)

        if (!granted()) requestPermissions(arrayOf(perm()), 1)
    }

    override fun onResume() {
        super.onResume()
        if (granted()) refresh()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (granted()) refresh()
        else info.text = "Izin foto ditolak. Aktifkan lewat Pengaturan > Aplikasi > Galeri > Izin."
    }

    private fun refresh() {
        photos = Photos.load(this)
        info.text = photos.size.toString() + " foto"
        (grid.adapter as BaseAdapter).notifyDataSetChanged()
    }
}
