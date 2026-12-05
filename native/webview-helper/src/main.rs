use std::io::{self, Read};
use std::sync::{Arc, Mutex};

use serde::{Deserialize, Serialize};
use tao::event::{Event, WindowEvent};
use tao::event_loop::{ControlFlow, EventLoopBuilder};
use tao::platform::run_return::EventLoopExtRunReturn;
use tao::window::WindowBuilder;
use wry::{PageLoadEvent, WebViewBuilder};

#[derive(Debug, Clone, Deserialize, Serialize)]
#[serde(tag = "type")]
enum WebViewTaskRequest {
    #[serde(rename = "solve_challenge")]
    SolveChallenge {
        url: String,
        #[serde(rename = "userAgent")]
        user_agent: Option<String>,
        #[serde(rename = "targetCookieNames", default = "default_cf_cookies")]
        target_cookie_names: Vec<String>,
        #[serde(default = "default_challenge_title")]
        title: String,
    },
    #[serde(rename = "login_cookies")]
    LoginCookies {
        url: String,
        #[serde(rename = "targetDomain")]
        target_domain: String,
        #[serde(rename = "requiredCookies")]
        required_cookies: Vec<String>,
        #[serde(rename = "userAgent")]
        user_agent: Option<String>,
        #[serde(default = "default_login_title")]
        title: String,
    },
    #[serde(rename = "oauth2_pkce")]
    OAuth2Pkce {
        url: String,
        #[serde(rename = "callbackUrlPrefix")]
        callback_url_prefix: String,
        #[serde(rename = "userAgent")]
        user_agent: Option<String>,
        #[serde(default = "default_oauth_title")]
        title: String,
    },
}

fn default_cf_cookies() -> Vec<String> {
    vec!["cf_clearance".to_string()]
}

fn default_challenge_title() -> String {
    "安全验证".to_string()
}

fn default_login_title() -> String {
    "网页登录".to_string()
}

fn default_oauth_title() -> String {
    "OAuth2 登录授权".to_string()
}

#[derive(Debug, Clone, Deserialize, Serialize, PartialEq, Eq)]
struct CookieItem {
    name: String,
    value: String,
    domain: Option<String>,
    path: Option<String>,
}

#[derive(Debug, Clone, Deserialize, Serialize, Default)]
struct WebViewTaskResult {
    cookies: Vec<CookieItem>,
    #[serde(rename = "userAgent")]
    user_agent: Option<String>,
    #[serde(rename = "finalUrl")]
    final_url: Option<String>,
    #[serde(rename = "callbackUrl")]
    callback_url: Option<String>,
    cancelled: bool,
    error: Option<String>,
}

#[derive(Debug, Clone)]
enum HelperEvent {
    PageFinished(String),
    NavigationMatched(String),
}

fn parse_request_from_args_or_stdin() -> Result<WebViewTaskRequest, String> {
    let args: Vec<String> = std::env::args().collect();
    if let Some(pos) = args.iter().position(|a| a == "--request") {
        if let Some(raw) = args.get(pos + 1) {
            return serde_json::from_str::<WebViewTaskRequest>(raw)
                .map_err(|e| format!("Invalid --request JSON: {e}"));
        }
    }
    let mut buf = String::new();
    io::stdin()
        .read_to_string(&mut buf)
        .map_err(|e| format!("Failed reading stdin: {e}"))?;
    let trimmed = buf.trim();
    if trimmed.is_empty() {
        return Err("Empty stdin request JSON".to_string());
    }
    serde_json::from_str::<WebViewTaskRequest>(trimmed)
        .map_err(|e| format!("Invalid stdin JSON: {e}"))
}

fn main() {
    let request = match parse_request_from_args_or_stdin() {
        Ok(req) => req,
        Err(err) => {
            let res = WebViewTaskResult {
                cancelled: true,
                error: Some(err),
                ..Default::default()
            };
            println!("{}", serde_json::to_string(&res).unwrap());
            return;
        }
    };

    let result = run_webview(request);
    println!("{}", serde_json::to_string(&result).unwrap());
}

fn run_webview(request: WebViewTaskRequest) -> WebViewTaskResult {
    let (initial_url, user_agent, title, oauth_prefix, cookie_check_url, required_cookies) =
        match &request {
            WebViewTaskRequest::SolveChallenge {
                url,
                user_agent,
                target_cookie_names,
                title,
            } => (
                url.clone(),
                user_agent.clone(),
                title.clone(),
                None,
                url.clone(),
                target_cookie_names.clone(),
            ),
            WebViewTaskRequest::LoginCookies {
                url,
                target_domain,
                required_cookies,
                user_agent,
                title,
            } => (
                url.clone(),
                user_agent.clone(),
                title.clone(),
                None,
                format!("https://{target_domain}/"),
                required_cookies.clone(),
            ),
            WebViewTaskRequest::OAuth2Pkce {
                url,
                callback_url_prefix,
                user_agent,
                title,
            } => (
                url.clone(),
                user_agent.clone(),
                title.clone(),
                Some(callback_url_prefix.clone()),
                url.clone(),
                Vec::new(),
            ),
        };

    let mut event_loop = EventLoopBuilder::<HelperEvent>::with_user_event().build();
    let proxy_nav = event_loop.create_proxy();
    let proxy_load = event_loop.create_proxy();

    let window = match WindowBuilder::new()
        .with_title(&title)
        .build(&event_loop)
    {
        Ok(w) => w,
        Err(e) => {
            return WebViewTaskResult {
                cancelled: true,
                error: Some(format!("Failed to create window: {e}")),
                ..Default::default()
            };
        }
    };

    let mut builder = WebViewBuilder::new().with_url(&initial_url);
    if let Some(ref ua) = user_agent {
        builder = builder.with_user_agent(ua);
    }

    if let Some(prefix) = oauth_prefix {
        builder = builder.with_navigation_handler(move |nav_url| {
            if nav_url.starts_with(&prefix) {
                let _ = proxy_nav.send_event(HelperEvent::NavigationMatched(nav_url));
                false
            } else {
                true
            }
        });
    }

    builder = builder.with_on_page_load_handler(move |event, url| {
        if matches!(event, PageLoadEvent::Finished) {
            let _ = proxy_load.send_event(HelperEvent::PageFinished(url));
        }
    });

    let webview = match builder.build(&window) {
        Ok(wv) => wv,
        Err(e) => {
            return WebViewTaskResult {
                cancelled: true,
                error: Some(format!("Failed to create webview: {e}")),
                ..Default::default()
            };
        }
    };

    let final_result = Arc::new(Mutex::new(WebViewTaskResult {
        user_agent: user_agent.clone(),
        final_url: Some(initial_url.clone()),
        cancelled: true,
        ..Default::default()
    }));
    let result_handle = Arc::clone(&final_result);
    let last_seen_url = Arc::new(Mutex::new(initial_url));

    event_loop.run_return(move |event, _, control_flow| {
        *control_flow = ControlFlow::Wait;

        match event {
            Event::UserEvent(HelperEvent::NavigationMatched(callback_url)) => {
                let cookies = extract_cookies(&webview, &cookie_check_url);
                if let Ok(mut guard) = result_handle.lock() {
                    guard.cookies = cookies;
                    guard.final_url = Some(callback_url.clone());
                    guard.callback_url = Some(callback_url);
                    guard.cancelled = false;
                }
                *control_flow = ControlFlow::Exit;
            }
            Event::UserEvent(HelperEvent::PageFinished(url)) => {
                if let Ok(mut u) = last_seen_url.lock() {
                    *u = url.clone();
                }
                let cookies = extract_cookies(&webview, &cookie_check_url);
                let all_present = !required_cookies.is_empty()
                    && required_cookies
                        .iter()
                        .all(|req_name| cookies.iter().any(|c| &c.name == req_name));
                if all_present {
                    if let Ok(mut guard) = result_handle.lock() {
                        guard.cookies = cookies;
                        guard.final_url = Some(url);
                        guard.cancelled = false;
                    }
                    *control_flow = ControlFlow::Exit;
                }
            }
            Event::WindowEvent {
                event: WindowEvent::CloseRequested,
                ..
            } => {
                // On manual close, still harvest any cookies collected so far if user solved manually
                let cookies = extract_cookies(&webview, &cookie_check_url);
                let latest_url = last_seen_url.lock().map(|g| g.clone()).ok();
                if let Ok(mut guard) = result_handle.lock() {
                    guard.cookies = cookies;
                    guard.final_url = latest_url;
                    guard.cancelled = guard.cookies.is_empty();
                }
                *control_flow = ControlFlow::Exit;
            }
            _ => (),
        }
    });

    final_result.lock().map(|g| g.clone()).unwrap_or_default()
}

fn extract_cookies(webview: &wry::WebView, url: &str) -> Vec<CookieItem> {
    webview
        .cookies_for_url(url)
        .unwrap_or_default()
        .into_iter()
        .map(|c| CookieItem {
            name: c.name().to_string(),
            value: c.value().to_string(),
            domain: c.domain().map(|d| d.to_string()),
            path: c.path().map(|p| p.to_string()),
        })
        .collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn roundtrips_all_request_variants_and_result() {
        let challenge_json = r#"{"type":"solve_challenge","url":"https://example.invalid/","targetCookieNames":["cf_clearance"]}"#;
        let parsed: WebViewTaskRequest = serde_json::from_str(challenge_json).unwrap();
        assert!(matches!(parsed, WebViewTaskRequest::SolveChallenge { .. }));

        let login_json = r#"{"type":"login_cookies","url":"https://example.invalid/login","targetDomain":"example.invalid","requiredCookies":["sid"]}"#;
        let parsed_login: WebViewTaskRequest = serde_json::from_str(login_json).unwrap();
        assert!(matches!(parsed_login, WebViewTaskRequest::LoginCookies { .. }));

        let oauth_json = r#"{"type":"oauth2_pkce","url":"https://example.invalid/auth","callbackUrlPrefix":"pixiv://account/login"}"#;
        let parsed_oauth: WebViewTaskRequest = serde_json::from_str(oauth_json).unwrap();
        assert!(matches!(parsed_oauth, WebViewTaskRequest::OAuth2Pkce { .. }));

        let res = WebViewTaskResult {
            cookies: vec![CookieItem {
                name: "cf_clearance".into(),
                value: "xyz".into(),
                domain: Some("example.invalid".into()),
                path: Some("/".into()),
            }],
            user_agent: Some("UA".into()),
            final_url: Some("https://example.invalid/".into()),
            callback_url: None,
            cancelled: false,
            error: None,
        };
        let encoded = serde_json::to_string(&res).unwrap();
        let decoded: WebViewTaskResult = serde_json::from_str(&encoded).unwrap();
        assert_eq!(decoded.cookies.len(), 1);
        assert_eq!(decoded.cookies[0].name, "cf_clearance");
    }
}
