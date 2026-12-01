/*	Activity Manager for Android
	Copyright 2015-2026 Rivoreo

        This program is free software; you can redistribute it and/or modify
        it under the terms of the GNU General Public License as published by
        the Free Software Foundation; either version 2 of the License, or (at
        your option) any later version.

        This program is distributed in the hope that it will be useful, but
        WITHOUT ANY WARRANTY; without even the implied warranty of
        MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
        General Public License for more details.
*/

package rivoreo.android.am;

import android.app.ListActivity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class PackageListActivity extends ListActivity implements Reloadable {
	private final static Comparator<PackageInfo> package_name_comparator = new Comparator<PackageInfo>() {
		private int compare(String a, String b) {
			int len1 = a.length();
			int len2 = b.length();
			int i = 0;
			while(i < len1 && i < len2) {
				char c1 = a.charAt(i);
				char c2 = b.charAt(i);
				if(c1 < c2) return -1;
				else if(c1 > c2) return 1;
				i++;
			}
			if(len1 < len2) return -1;
			else if(len1 > len2) return 1;
			return 0;
		}
		@Override
		public int compare(PackageInfo lhs, PackageInfo rhs) {
			return compare(lhs.packageName, rhs.packageName);
		}
	};

	public class PackageListAdapter extends BaseAdapter {
		Context context;
		List<PackageInfo> package_list;

		public PackageListAdapter(Context context) {
			//super(context, R.layout.package_list_item);
			this.context = context;
			package_list = context.getPackageManager().getInstalledPackages(0);
			Collections.sort(package_list, package_name_comparator);
		}

		public Object getItem(int position) {
			return position;
		}

		public long getItemId(int position) {
			return position;
		}

		public int getCount() {
			return package_list == null ? 0 : package_list.size();
		}

		public void bindView(View view, PackageInfo info) {
			ImageView icon = (ImageView)view.findViewById(R.id.icon);
			TextView name = (TextView)view.findViewById(R.id.name);
			TextView description = (TextView)view.findViewById(R.id.description);
			icon.setImageDrawable(info.applicationInfo.loadIcon(getPackageManager()));
			//name.setText(info.applicationInfo.loadLabel(getPackageManager()).toString());
			name.setText(info.packageName);
			//description.setText(info.packageName);
			//description.setText(info.applicationInfo.loadLabel(getPackageManager()).toString());
			CharSequence label = info.applicationInfo.nonLocalizedLabel;
			/*
			if(label != null) description.setText(label);
			else if(info.applicationInfo.labelRes != 0) {
				label = getPackageManager().getText(info.packageName, info.applicationInfo.labelRes, info.applicationInfo);
				if(label != null) description.setText(label.toString().trim());
			}*/
			if(label == null && info.applicationInfo.labelRes != 0) {
				label = getPackageManager().getText(info.packageName, info.applicationInfo.labelRes, info.applicationInfo);
				if(label != null) label = label.toString().trim();
			}
			description.setText(label);
			view.setContentDescription(info.packageName);
		}

		@Override
		public View getView(int position, View convertView, ViewGroup parent) {
			View r;
			if (convertView == null) {
				r = ((LayoutInflater)context.getSystemService(
					Context.LAYOUT_INFLATER_SERVICE)).inflate(R.layout.package_list_item, parent, false);
			} else {
				r = convertView;
			}
			bindView(r, package_list.get(position));
			return r;
		}
	}

	private PackageListAdapter adapter;

	private void load_packages() {
		//Log.i("method", "PackageListActivity::load_packages()");
		adapter = new PackageListAdapter(this);
		setListAdapter(adapter);
	}

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		//setContentView(R.layout.activity_package_list);
		load_packages();
	}

	@Override
	protected void onListItemClick(ListView l, View v, int pos, long id) {
		//String package_name = ((TextView)v.findViewById(R.id.description)).toString();
		//Toast.makeText(this, v.getContentDescription(), Toast.LENGTH_SHORT).show();

		String package_name = v.getContentDescription().toString();
		if(package_name.isEmpty()) return;
		Intent intent = new Intent(null, Uri.fromParts("package", package_name, null));
		intent.setClass(this, ActivityListActivity.class);
		startActivity(intent);
	}

	public void reload() {
		load_packages();
	}
}
