package online.mangoad.apk3rade;

import online.mangoad.core.*;

import android.view.View;
import android.view.ViewGroup;
import androidx.recyclerview.widget.RecyclerView;
import java.util.*;

abstract class Adp extends RecyclerView.Adapter<Adp.VH> {
  static class VH extends RecyclerView.ViewHolder { VH(View v) { super(v); } }
  final List<Object> items = new ArrayList<>();
  abstract int type(Object o);
  abstract View make(int type);
  abstract void bind(View v, Object o, int type);
  @Override public int getItemViewType(int p) { return type(items.get(p)); }
  @Override public VH onCreateViewHolder(ViewGroup g, int t) { View v; try { v = make(t); } catch (Throwable x) { v = new View(g.getContext()); } return new VH(v); }
  @Override public void onBindViewHolder(VH h, int p) { try { bind(h.itemView, items.get(p), getItemViewType(p)); } catch (Throwable t) { android.util.Log.w("EBEK", "bind", t); } }
  @Override public int getItemCount() { return items.size(); }
  void set(List<?> l) { items.clear(); items.addAll(l); notifyDataSetChanged(); }
}
