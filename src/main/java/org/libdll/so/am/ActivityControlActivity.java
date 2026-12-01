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

package org.libdll.so.am;

import android.app.ActionBar;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

public class ActivityControlActivity extends Activity implements View.OnClickListener {
	private String activity_name;
	private String package_name;
	private ComponentName activity_component_name;

	private CheckBox data_uri_checkbox;
	private EditText edit_text_uri;

	@Override
	protected void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		setContentView(R.layout.activity_activity_control);
		//activity_name = getIntent().getData().getSchemeSpecificPart();
		String path;
		try {
			path = getIntent().getData().getPath();
		} catch(NullPointerException e) {
			Toast.makeText(this, String.format("%s\n%s", getString(R.string.get_component_name_failed), getString(R.string.unexpected_data_in_activity)), Toast.LENGTH_SHORT).show();
			finish();
			return;
		}
		int slash_index = path.lastIndexOf('/');
		if(slash_index <= 0) {
			Toast.makeText(this, String.format("%s\n%s", getString(R.string.get_component_name_failed), getString(R.string.unexpected_data_in_activity)), Toast.LENGTH_SHORT).show();
			finish();
			return;
		}
		activity_name = path.substring(slash_index + 1);
		package_name = path.substring(1, slash_index);
		activity_component_name = new ComponentName(package_name, activity_name);
		PackageManager pm = getPackageManager();
		ActionBar action_bar = getActionBar();
		if(action_bar != null) {
			//action_bar.setTitle(activity_name);
			action_bar.setTitle(path.substring(1));
			try {
				action_bar.setIcon(pm.getActivityIcon(activity_component_name));
			} catch(PackageManager.NameNotFoundException e) {
				//e.printStackTrace();
				Toast.makeText(this, R.string.component_not_found, Toast.LENGTH_SHORT).show();
				finish();
			}
		}
		Button button_start = (Button)findViewById(R.id.button_start);
		Button button_start_with_root = (Button)findViewById(R.id.button_start_with_root);
		Button terminate_button = (Button)findViewById(R.id.terminate_button);
		Button terminate_processes_button = (Button)findViewById(R.id.terminate_processes_button);
		button_start.setOnClickListener(this);
		button_start_with_root.setOnClickListener(this);
		terminate_button.setOnClickListener(this);
		terminate_processes_button.setOnClickListener(this);

		ActivityInfo info;
		try {
			info = pm.getActivityInfo(activity_component_name, 0);
		} catch(PackageManager.NameNotFoundException e) {
			e.printStackTrace();
			return;
		}

		TextView text_label_value = (TextView)findViewById(R.id.text_label_value);
		if(info.nonLocalizedLabel != null) text_label_value.setText(info.nonLocalizedLabel);
		else if(info.labelRes != 0) text_label_value.setText(pm.getText(package_name, info.labelRes, info.applicationInfo));

		TextView text_permission_value = (TextView)findViewById(R.id.text_permission_value);
		if(info.permission != null) text_permission_value.setText(info.permission);

		TextView text_launch_mode_value = (TextView)findViewById(R.id.text_launch_mode_value);
		switch(info.launchMode) {
			case ActivityInfo.LAUNCH_MULTIPLE:
				text_launch_mode_value.setText(R.string.launch_multiple);
				break;
			case ActivityInfo.LAUNCH_SINGLE_TOP:
				text_launch_mode_value.setText(R.string.launch_single_top);
				break;
			case ActivityInfo.LAUNCH_SINGLE_TASK:
				text_launch_mode_value.setText(R.string.launch_single_task);
				break;
			case ActivityInfo.LAUNCH_SINGLE_INSTANCE:
				text_launch_mode_value.setText(R.string.launch_single_instance);
				break;
		}

		data_uri_checkbox = (CheckBox)findViewById(R.id.data_uri_checkbox);
		data_uri_checkbox.setOnClickListener(this);
		edit_text_uri = (EditText)findViewById(R.id.edit_text_uri);
	}


	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		// Inflate the menu; this adds items to the action bar if it is present.
		getMenuInflater().inflate(R.menu.menu_activity_control, menu);
		return true;
	}

	@Override
	public boolean onOptionsItemSelected(MenuItem item) {
		// Handle action bar item clicks here. The action bar will
		// automatically handle clicks on the Home/Up button, so long
		// as you specify a parent activity in AndroidManifest.xml.

		return super.onOptionsItemSelected(item);
	}

	private void start_activity() {
		Intent intent = new Intent();
		//intent.setComponent(new ComponentName(package_name, activity_name));
		intent.setComponent(activity_component_name);
		if(data_uri_checkbox.isChecked()) {
			Uri uri = Uri.parse(edit_text_uri.getText().toString());
			intent.setData(uri);
		}
		try {
			startActivity(intent);
		} catch(RuntimeException e) {
			(new AlertDialog.Builder(this)).setTitle(R.string.title_activity_start_failed).setMessage(e.getMessage()).show();
		}
	}

	private void start_activity_from_app_process() {
		try {
			RootShell shell = RootShell.get_instance(this);
			if(shell == null) return;
			shell.write_line("export PATH=/system/bin:/sbin");
			shell.write_line("export LD_LIBRARY_PATH=/system/lib");
			shell.write_line("export CLASSPATH=/system/framework/am.jar");
			//String command_line = String.format("app_process /system/bin com.android.commands.am.Am start %s/%s", package_name, activity_name);
			StringBuilder command_line = new StringBuilder("app_process /system/bin com.android.commands.am.Am start ");
			if(data_uri_checkbox.isChecked()) command_line.append("-d '").append(edit_text_uri.getText().toString()).append("' ");
			command_line.append(package_name).append("/").append(activity_name);
			shell.write_line(command_line.toString());
		} catch(IOException e) {
			e.printStackTrace();
			(new AlertDialog.Builder(this)).setTitle(R.string.title_activity_start_failed).setMessage(e.getMessage()).show();
		}
	}

	private void terminate() {
		ActivityManager system_am = (ActivityManager)getSystemService(Context.ACTIVITY_SERVICE);
		List<ActivityManager.RunningTaskInfo> alltasks = system_am.getRunningTasks(Integer.MAX_VALUE);
		Method removetask_method;
		try {
			removetask_method = ActivityManager.class.getDeclaredMethod("removeTask", new Class[] { int.class, int.class });
		} catch(NoSuchMethodException e) {
			e.printStackTrace();
			(new AlertDialog.Builder(this)).setTitle(e.getClass().getName()).setMessage(e.getMessage()).show();
			return;
		}
		PackageManager pm = getPackageManager();
		for(ActivityManager.RunningTaskInfo task_info : alltasks) {
			ActivityInfo activity_info;
			try {
				activity_info = pm.getActivityInfo(task_info.topActivity, 0);
			} catch(PackageManager.NameNotFoundException e) {
				e.printStackTrace();
				continue;
			}
			if(!activity_info.name.equals(activity_name)) continue;
			//Toast.makeText(this, activity_info.name, Toast.LENGTH_SHORT).show();
			int id = task_info.id;
			//system_am.removeTask(id,0);
			try {
				try {
					removetask_method.invoke(system_am, Integer.valueOf(id), Integer.valueOf(0));
				} catch(InvocationTargetException e) {
					Throwable cause = e.getCause();
					throw cause instanceof Exception ? (Exception)cause : e;
				}
			} catch(Exception e) {
				e.printStackTrace();
				(new AlertDialog.Builder(this)).setTitle(e.getClass().getName()).setMessage(e.getMessage()).show();
				return;
			}
		}
	}

	private void terminate_processes() {
		try {
			RootShell shell = RootShell.get_instance(this);
			if(shell == null) return;
			ActivityManager system_am = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
			List<ActivityManager.RunningTaskInfo> task_info_list = system_am.getRunningTasks(Integer.MAX_VALUE);
			List<ActivityManager.RunningAppProcessInfo> proc_info_list = system_am.getRunningAppProcesses();
			if(proc_info_list == null) {
				(new AlertDialog.Builder(this)).setMessage(R.string.no_running_processes);
				return;
			}
			PackageManager pm = getPackageManager();
			int signal_sent_count = 0;
			for(ActivityManager.RunningTaskInfo task_info : task_info_list) {
				ActivityInfo activity_info;
				try {
					activity_info = pm.getActivityInfo(task_info.topActivity, 0);
				} catch(PackageManager.NameNotFoundException e) {
					e.printStackTrace();
					continue;
				}
				if(!activity_info.name.equals(activity_name)) continue;
				for(ActivityManager.RunningAppProcessInfo info : proc_info_list) {
					//Log.d("terminate_processes", String.format("name \"%s\", pid %d, uid %d", info.processName, info.pid, info.uid));
					for(String pkg : info.pkgList) {
						//Log.d("terminate_processes", pkg);
						if(pkg.equals(task_info.topActivity.getPackageName())) {
							shell.write_line("kill " + String.valueOf(info.pid));
							signal_sent_count++;
							break;
						}
					}
				}
			}
			Toast.makeText(
				this,
				signal_sent_count == 0 ?
					getText(R.string.process_not_found) : String.format(getText(R.string.signal_sent_to_processes).toString(), signal_sent_count),
				Toast.LENGTH_SHORT
			).show();
		} catch(IOException e) {
			e.printStackTrace();
			(new AlertDialog.Builder(this)).setTitle(R.string.terminate_processes_failed).setMessage(e.getMessage()).show();
		}
	}

	@Override
	public void onClick(View v) {
		int id = v.getId();
		switch(id) {
			case R.id.button_start:
				start_activity();
				break;
			case R.id.button_start_with_root:
				start_activity_from_app_process();
				break;
			case R.id.terminate_button:
				terminate();
				break;
			case R.id.terminate_processes_button:
				terminate_processes();
				break;
			case R.id.data_uri_checkbox:
				edit_text_uri.setEnabled(data_uri_checkbox.isChecked());
				break;
		}
	}
}
