use std::collections::BTreeSet;

use jni::{
    objects::{JObject, JString},
    sys::jstring,
    JNIEnv,
};

#[no_mangle]
pub extern "system" fn Java_com_example_appkeeper_MainActivity_toggleSelection(
    mut env: JNIEnv,
    _this: JObject,
    current: JString,
    package_name: JString,
) -> jstring {
    let current = match env.get_string(&current) {
        Ok(value) => value.to_string_lossy().into_owned(),
        Err(_) => return std::ptr::null_mut(),
    };
    let package_name = match env.get_string(&package_name) {
        Ok(value) => value.to_string_lossy().into_owned(),
        Err(_) => return std::ptr::null_mut(),
    };

    let mut packages: BTreeSet<String> = current
        .lines()
        .filter(|line| !line.is_empty())
        .map(str::to_owned)
        .collect();
    if !packages.remove(&package_name) {
        packages.insert(package_name);
    }
    match env.new_string(packages.into_iter().collect::<Vec<_>>().join("\n")) {
        Ok(value) => value.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}
