//! PandaFox Alpha — Core Browser Logic (Rust)
//!
//! Responsibilities kept in Rust:
//! - Deterministic omnibox parsing (URL detection vs Google search query building)
//! - Safe URI scheme filtering (blocks javascript:, file:, data:, content:, intent:)
//! - Percent-encoding for search queries
//! - Clean display host formatting for the address bar
//!
//! GeckoView rendering, Android lifecycle, permissions, and Compose UI remain in Kotlin.

use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;

const GOOGLE_SEARCH_PREFIX: &str = "https://www.google.com/search?q=";
const BLOCKED_PREFIX: &str = "BLOCKED:";
const EMPTY_SENTINEL: &str = "";

fn percent_encode_query(input: &str) -> String {
    let mut out = String::with_capacity(input.len() + 16);
    for b in input.bytes() {
        match b {
            b'A'..=b'Z' | b'a'..=b'z' | b'0'..=b'9' | b'-' | b'_' | b'.' | b'~' => {
                out.push(b as char);
            }
            b' ' => out.push('+'),
            _ => {
                out.push('%');
                let hex = b"0123456789ABCDEF";
                out.push(hex[(b >> 4) as usize] as char);
                out.push(hex[(b & 0x0F) as usize] as char);
            }
        }
    }
    out
}

fn is_dangerous_scheme(lower: &str) -> Option<&'static str> {
    const BLOCKED: &[&str] = &["javascript:", "file:", "content:", "data:", "intent:", "vbscript:"];
    for scheme in BLOCKED {
        if lower.starts_with(scheme) {
            return Some(&scheme[..scheme.len() - 1]);
        }
    }
    None
}

fn looks_like_host(input: &str) -> bool {
    if input.is_empty() || input.chars().any(char::is_whitespace) {
        return false;
    }
    let authority = input.split('/').next().unwrap_or(input);
    let authority = authority.split('?').next().unwrap_or(authority);
    let authority = authority.split('#').next().unwrap_or(authority);
    let host_part = authority.split(':').next().unwrap_or(authority);
    let lower = host_part.to_ascii_lowercase();

    if lower == "localhost" {
        return true;
    }
    // Basic IPv4 check
    let octets: Vec<&str> = lower.split('.').collect();
    if octets.len() == 4 && octets.iter().all(|o| o.parse::<u8>().is_ok()) {
        return true;
    }
    // Domain name check: contains dot, valid TLD length >= 2, no empty or hyphen-bounded labels
    if let Some(dot_pos) = lower.rfind('.') {
        if dot_pos > 0 && dot_pos + 2 < lower.len() {
            let tld = &lower[dot_pos + 1..];
            let labels_valid = lower.split('.').all(|label| {
                !label.is_empty()
                    && !label.starts_with('-')
                    && !label.ends_with('-')
                    && label.chars().all(|c| c.is_ascii_alphanumeric() || c == '-')
            });
            if labels_valid && tld.chars().all(|c| c.is_ascii_alphabetic()) {
                return true;
            }
        }
    }
    false
}

fn is_local_address(input: &str) -> bool {
    let authority = input.split('/').next().unwrap_or(input);
    let host = authority.split(':').next().unwrap_or(authority).to_ascii_lowercase();
    host == "localhost" || host == "127.0.0.1"
}

pub fn resolve_omnibox_input(raw: &str) -> String {
    let trimmed = raw.trim();
    if trimmed.is_empty() {
        return EMPTY_SENTINEL.to_string();
    }
    let lower = trimmed.to_ascii_lowercase();

    if let Some(blocked) = is_dangerous_scheme(&lower) {
        return format!("{BLOCKED_PREFIX}{blocked}");
    }

    if lower.starts_with("https://") || lower.starts_with("http://") {
        let rest = if lower.starts_with("https://") {
            &trimmed[8..]
        } else {
            &trimmed[7..]
        };
        let authority = rest
            .split('/')
            .next()
            .unwrap_or(rest)
            .split('?')
            .next()
            .unwrap_or(rest)
            .split('#')
            .next()
            .unwrap_or(rest);
        if authority.is_empty() {
            return EMPTY_SENTINEL.to_string();
        }
        return trimmed.to_string();
    }

    if lower == "about:blank" {
        return "about:blank".to_string();
    }

    if looks_like_host(trimmed) {
        let scheme = if is_local_address(trimmed) {
            "http://"
        } else {
            "https://"
        };
        return format!("{scheme}{trimmed}");
    }

    format!("{GOOGLE_SEARCH_PREFIX}{}", percent_encode_query(trimmed))
}

pub fn is_allowed_navigation_scheme(url: &str) -> bool {
    let lower = url.trim().to_ascii_lowercase();
    lower.starts_with("https://") || lower.starts_with("http://") || lower == "about:blank"
}

pub fn format_display_host(url: &str) -> String {
    let trimmed = url.trim();
    if trimmed.is_empty() || trimmed.eq_ignore_ascii_case("about:blank") {
        return String::new();
    }
    let lower = trimmed.to_ascii_lowercase();
    let without_scheme = if lower.starts_with("https://") {
        &trimmed[8..]
    } else if lower.starts_with("http://") {
        &trimmed[7..]
    } else {
        trimmed
    };
    let authority = without_scheme
        .split('/')
        .next()
        .unwrap_or(without_scheme)
        .split('?')
        .next()
        .unwrap_or(without_scheme)
        .split('#')
        .next()
        .unwrap_or(without_scheme);
    if authority.len() >= 4 && authority[..4].eq_ignore_ascii_case("www.") {
        authority[4..].to_string()
    } else {
        authority.to_string()
    }
}

// ---------------------------------------------------------------------------
// JNI exports for com.example.core.NativeRustBridge
// ---------------------------------------------------------------------------

#[no_mangle]
pub extern "system" fn Java_com_example_core_NativeRustBridge_nativeResolveOmniboxInput<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    input: JString<'local>,
) -> jstring {
    let input_str: String = match env.get_string(&input) {
        Ok(s) => s.into(),
        Err(_) => return env.new_string("").map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut()),
    };
    let result = resolve_omnibox_input(&input_str);
    env.new_string(result)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_example_core_NativeRustBridge_nativeIsAllowedScheme<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    url: JString<'local>,
) -> jboolean {
    let url_str: String = match env.get_string(&url) {
        Ok(s) => s.into(),
        Err(_) => return JNI_FALSE,
    };
    if is_allowed_navigation_scheme(&url_str) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_example_core_NativeRustBridge_nativeFormatDisplayHost<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    url: JString<'local>,
) -> jstring {
    let url_str: String = match env.get_string(&url) {
        Ok(s) => s.into(),
        Err(_) => return env.new_string("").map(|s| s.into_raw()).unwrap_or(std::ptr::null_mut()),
    };
    let result = format_display_host(&url_str);
    env.new_string(result)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn resolves_domains_and_queries() {
        assert_eq!(resolve_omnibox_input("mozilla.org"), "https://mozilla.org");
        assert_eq!(resolve_omnibox_input("localhost:8080"), "http://localhost:8080");
        assert_eq!(
            resolve_omnibox_input("rust android geckoview"),
            "https://www.google.com/search?q=rust+android+geckoview"
        );
        assert_eq!(resolve_omnibox_input("javascript:alert(1)"), "BLOCKED:javascript");
    }

    #[test]
    fn formats_display_hosts() {
        assert_eq!(format_display_host("https://www.mozilla.org/en-US/"), "mozilla.org");
        assert_eq!(format_display_host("HTTPS://WWW.EXAMPLE.COM/test"), "EXAMPLE.COM");
        assert_eq!(format_display_host("about:blank"), "");
    }

    #[test]
    fn rejects_empty_schemes_and_malformed_hosts() {
        assert_eq!(resolve_omnibox_input("https://"), "");
        assert_eq!(resolve_omnibox_input("http://"), "");
        assert_eq!(
            resolve_omnibox_input("foo..com"),
            "https://www.google.com/search?q=foo..com"
        );
        assert_eq!(
            resolve_omnibox_input("-bad.com"),
            "https://www.google.com/search?q=-bad.com"
        );
    }
}
