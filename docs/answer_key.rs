//! Prints the PC's commands as an answer key for the Android app.
use super::*;
use crate::catalog::{Category, Device, ImageFormat};
use crate::options::*;
use crate::probe::StreamInfo;
use serde_json::{Value, json};

fn diff(a: &Value, b: &Value) -> Option<Value> {
    if a == b { return None; }
    if let (Value::Object(x), Value::Object(y)) = (a, b) {
        let m: serde_json::Map<_, _> = y.iter()
            .filter_map(|(k, v)| diff(x.get(k).unwrap_or(&Value::Null), v).map(|d| (k.clone(), d)))
            .collect();
        return Some(Value::Object(m));
    }
    Some(b.clone())
}
fn vid(name: &str) -> Input { let mut i = input(name, media(true, true, 100.0)); i.info.fps = Some(30.0); i }
fn silent(name: &str) -> Input { let mut i = vid(name); i.info.has_audio = false; i }
fn snd(name: &str) -> Input {
    let mut i = input(name, media(false, true, 60.0)); i.info.fps = None;
    i.info.streams = vec![StreamInfo { kind: "audio".into(), sample_rate: Some(44_100), channels: Some(2), ..Default::default() }];
    i.info.stream_count = 1; i
}
fn pic(name: &str) -> Input { let mut i = input(name, media(true, false, 0.0)); i.info.duration_s = None; i.info.fps = None; i }

fn in_scope(t: Tool) -> bool {
    !matches!(t, Tool::ToImage(_) | Tool::JoinImages | Tool::RemoveImageMetadata | Tool::MediaInfo | Tool::ImagesToPdf
        | Tool::ToAudio(AudioFormat::Ape) | Tool::Download | Tool::Record | Tool::RecordAudio | Tool::Screenshot)
        && !matches!(t.category(), Category::Document | Category::Rom)
}
fn usual(t: Tool) -> (Vec<Input>, &'static str) {
    match t {
        Tool::ToVideo(f) => (vec![vid("a.mkv")], Box::leak(format!("/out/o.{}", f.ext()).into_boxed_str())),
        Tool::ToAudio(f) => (vec![vid("a.mkv")], Box::leak(format!("/out/o.{}", f.ext()).into_boxed_str())),
        Tool::JoinVideo => (vec![vid("a.mp4"), vid("b.mp4")], "/out/o.mp4"),
        Tool::VideoMix => (vec![vid("a.mp4"), vid("b.mp4")], "/out/o.mp4"),
        Tool::Slideshow => (vec![pic("a.jpg"), pic("b.jpg"), pic("c.png")], "/out/o.mp4"),
        Tool::JoinAudio | Tool::AudioMix => (vec![snd("a.mp3"), snd("b.mp3")], "/out/o.mp3"),
        Tool::Mux => (vec![vid("a.mp4"), snd("b.mp3")], "/out/o.mkv"),
        Tool::AddSubtitles => (vec![vid("a.mp4")], "/out/o.mkv"),
        Tool::ExtractSubtitles => { let mut i = vid("a.mkv"); i.info.has_subtitles = true; (vec![i], "/out/o.srt") }
        Tool::Volume | Tool::Normalize | Tool::AudioDenoise | Tool::TrimSilence | Tool::Karaoke => (vec![snd("a.mp3")], "/out/o.flac"),
        Tool::EditTags => (vec![snd("a.mp3")], "/out/o.mp3"),
        Tool::WaveformVideo => (vec![snd("a.mp3")], "/out/o.mp4"),
        Tool::ThumbnailSheet => (vec![vid("a.mp4")], "/out/o.png"),
        Tool::ExtractFrames | Tool::Split => (vec![vid("a.mp4")], "/out/dir"),
        Tool::Reverse | Tool::Fade => (vec![vid("a.mp4")], "/out/o.mkv"),
        _ => (vec![vid("a.mp4")], "/out/o.mp4"),
    }
}

#[test]
fn write_answer_key() {
    let base = serde_json::to_value(Options::default()).unwrap();
    let mut out: Vec<Value> = Vec::new();
    let mut add = |name: String, t: Tool, inputs: Vec<Input>, o: &str, opts: Options| {
        let r = build(t, &inputs, Path::new(o), &opts);
        let files: Vec<Value> = inputs.iter().map(|i| json!({
            "path": i.path, "duration": i.info.duration_s, "video": i.info.has_video, "audio": i.info.has_audio,
            "width": i.info.width, "height": i.info.height, "fps": i.info.fps, "subtitles": i.info.has_subtitles,
            "sampleRate": i.info.streams.iter().find_map(|s| s.sample_rate) })).collect();
        let mut c = json!({ "name": name, "tool": t, "inputs": files, "output": o,
            "options": diff(&base, &serde_json::to_value(&opts).unwrap()).unwrap_or(json!({})) });
        match r {
            Ok(p) => { c["args"] = json!(p.args.iter().map(|a| a.to_string_lossy()).collect::<Vec<_>>());
                c["expectedSecs"] = json!(p.expected_secs); c["memoryLimit"] = json!(p.memory_limit); }
            Err(e) => c["error"] = json!(format!("{e:?}").split(['(', ' ', '{']).next().unwrap()),
        }
        out.push(c);
    };
    // Every tool as it comes.
    let mut all: Vec<Tool> = Vec::new();
    for c in Category::ALL { for t in c.tools() { if in_scope(t) && !all.contains(&t) { all.push(t); } } }
    for t in &all {
        let (i, o) = usual(*t);
        let mut opts = Options::default();
        if *t == Tool::Crop { opts.edit.crop = Some(Rect { x: 10, y: 20, w: 640, h: 360 }); }
        if *t == Tool::Rotate { opts.orientation.turns = 1; }
        if *t == Tool::AddSubtitles { opts.edit.subtitle = Some("/in/s.srt".into()); }
        if *t == Tool::EditTags { opts.media_tools.title = "שלום".into(); opts.media_tools.artist = "A".into(); }
        add(format!("{t:?} default"), *t, i, o, opts);
    }
    let mp4 = Tool::ToVideo(VideoFormat::Mp4);
    let mut v = |name: &str, t: Tool, f: &dyn Fn(&mut Options)| {
        let (i, o) = usual(t); let mut opts = Options::default(); f(&mut opts); add(name.into(), t, i, o, opts);
    };
    for q in [Quality::High, Quality::Low] {
        for f in VideoFormat::ALL { v(&format!("{f:?} {q:?}"), Tool::ToVideo(f), &|o| o.quality = q); }
        for f in AudioFormat::ALL { if f != AudioFormat::Ape { v(&format!("{f:?} {q:?}"), Tool::ToAudio(f), &|o| o.quality = q); } }
    }
    for r in [Resolution::P2160, Resolution::P1440, Resolution::P1080, Resolution::P720, Resolution::P480, Resolution::P360, Resolution::P240] {
        v(&format!("Mp4 {r:?}"), mp4, &|o| o.resolution = r);
    }
    v("Gif 240", Tool::ToVideo(VideoFormat::Gif), &|o| o.resolution = Resolution::P240);
    for e in [VideoEncoder::H264, VideoEncoder::H265, VideoEncoder::Av1, VideoEncoder::Vp9] {
        for f in [VideoFormat::Mp4, VideoFormat::Mkv, VideoFormat::Webm, VideoFormat::Avi] { v(&format!("{f:?} {e:?}"), Tool::ToVideo(f), &|o| o.video.encoder = e); }
    }
    v("Mp4 bitrate fps sound", mp4, &|o| { o.video.bitrate_kbps = Some(2500); o.video.fps = Some(25); o.audio.bitrate_kbps = Some(96); o.audio.sample_rate = Some(44_100); o.audio.channels = Channels::Mono; o.audio.volume_db = 3.0; });
    v("Mp3 sound settings", Tool::ToAudio(AudioFormat::Mp3), &|o| { o.audio.bitrate_kbps = Some(320); o.audio.sample_rate = Some(48_000); o.audio.channels = Channels::Stereo; o.audio.volume_db = -6.0; });
    v("Mp4 trimmed", mp4, &|o| { o.edit.trim_start = "0:05".into(); o.edit.trim_end = "1:02.5".into(); });
    v("Mp4 trimmed from start only", mp4, &|o| o.edit.trim_start = "10".into());
    v("Mp4 bad time", mp4, &|o| o.edit.trim_start = "abc".into());
    v("Mp4 end before start", mp4, &|o| { o.edit.trim_start = "20".into(); o.edit.trim_end = "10".into(); });
    for r in [Rotation::Clockwise, Rotation::CounterClockwise, Rotation::UpsideDown, Rotation::FlipHorizontal, Rotation::FlipVertical] { v(&format!("Mp4 edit {r:?}"), mp4, &|o| o.edit.rotation = Some(r)); }
    v("Mp4 crop", mp4, &|o| o.edit.crop = Some(Rect { x: 0, y: 0, w: 101, h: 99 }));
    v("Mp4 crop outside", mp4, &|o| o.edit.crop = Some(Rect { x: 1900, y: 0, w: 640, h: 360 }));
    v("Mp4 burned subtitles, hard name", mp4, &|o| o.edit.subtitle = Some("/s/it's: a,b.srt".into()));
    for c in [Corner::TopLeft, Corner::TopRight, Corner::BottomLeft, Corner::BottomRight, Corner::Center] { v(&format!("Mp4 watermark {c:?}"), mp4, &|o| { o.edit.watermark = Some("/in/logo.png".into()); o.edit.watermark_corner = Some(c); }); }
    v("Mp4 all edits together", mp4, &|o| { o.edit.trim_start = "1".into(); o.edit.trim_end = "9".into(); o.edit.crop = Some(Rect { x: 10, y: 20, w: 640, h: 360 }); o.edit.rotation = Some(Rotation::Clockwise); o.edit.subtitle = Some("/in/s.srt".into()); o.edit.watermark = Some("/in/logo.png".into()); o.edit.watermark_corner = Some(Corner::BottomRight); o.resolution = Resolution::P480; });
    v("Trim fast", Tool::Trim, &|o| { o.edit.trim_start = "5".into(); o.edit.trim_end = "15".into(); });
    v("Trim exact", Tool::Trim, &|o| { o.edit.trim_start = "5".into(); o.edit.trim_end = "15".into(); o.stream_copy = false; });
    for mb in [1, 8, 100] { v(&format!("Compress {mb}"), Tool::Compress, &|o| o.target_size_mb = mb); }
    for turns in 0..4u8 { for mirror in [false, true] { v(&format!("Rotate {turns} {mirror}"), Tool::Rotate, &|o| { o.orientation.turns = turns; o.orientation.mirror = mirror; }); } }
    for s in [0.25f32, 0.5, 2.0, 4.0] { v(&format!("Speed {s}"), Tool::Speed, &|o| o.speed = s); }
    v("Volume up", Tool::Volume, &|o| o.audio.volume_db = 6.0);
    v("Volume too much", Tool::Volume, &|o| o.audio.volume_db = 500.0);
    v("Split 3 parts", Tool::Split, &|o| { o.split_by_parts = true; o.split_parts = 3; });
    v("Split 30 s exact", Tool::Split, &|o| { o.split_secs = 30.0; o.stream_copy = false; });
    v("Frames all png", Tool::ExtractFrames, &|o| { o.frame_mode = FrameMode::All; o.frame_format = ImageFormat::Png; });
    v("Frames at times", Tool::ExtractFrames, &|o| { o.frame_mode = FrameMode::Times; o.frame_times = vec![1.5, 20.0]; });
    v("Frames no times", Tool::ExtractFrames, &|o| o.frame_mode = FrameMode::Times);
    v("Remove logo", Tool::Delogo, &|o| o.delogo = Rect { x: 1700, y: 20, w: 200, h: 80 });
    for t in [SlideTransition::Cut, SlideTransition::Fade, SlideTransition::SlideLeft, SlideTransition::Random] { v(&format!("Slideshow {t:?}"), Tool::Slideshow, &|o| { o.slide_transition = t; o.slide_random_seed = 7; o.slide_duration = 3.0; }); }
    for l in [MixLayout::TopBottom, MixLayout::PictureInPicture] { v(&format!("VideoMix {l:?}"), Tool::VideoMix, &|o| o.mix_layout = l); }
    v("JoinAudio flac", Tool::JoinAudio, &|o| o.join_audio_format = AudioFormat::Flac);
    v("Fade only out", Tool::Fade, &|o| { o.media_tools.fade_in_s = 0.0; o.media_tools.fade_out_s = 3.0; });
    v("Fade nothing", Tool::Fade, &|o| { o.media_tools.fade_in_s = 0.0; o.media_tools.fade_out_s = 0.0; });
    v("Denoise strong", Tool::Denoise, &|o| o.media_tools.denoise_strength = 9.0);
    v("Sharpen strong", Tool::Sharpen, &|o| o.media_tools.sharpen_strength = 1.5);
    v("AudioDenoise light", Tool::AudioDenoise, &|o| o.media_tools.noise_reduction_db = 6.0);
    v("Karaoke half", Tool::Karaoke, &|o| o.media_tools.vocal_reduction_percent = 50.0);
    v("Karaoke zero", Tool::Karaoke, &|o| o.media_tools.vocal_reduction_percent = 0.0);
    v("Sheet 3x5", Tool::ThumbnailSheet, &|o| { o.media_tools.sheet_columns = 3; o.media_tools.sheet_rows = 5; });
    v("Spectrum", Tool::WaveformVideo, &|o| o.media_tools.spectrum = true);
    v("Tags cover m4a", Tool::EditTags, &|o| { o.media_tools.tag_format = AudioFormat::M4a; o.media_tools.album = "B".into(); o.media_tools.cover = Some("/in/c.jpg".into()); });
    v("Tags remove cover", Tool::EditTags, &|o| o.media_tools.remove_cover = true);
    // Files that do not fit.
    for t in [mp4, Tool::Reverse, Tool::Compress, Tool::Speed, Tool::RemoveAudio, Tool::ThumbnailSheet, Tool::ToDevice(Device::Whatsapp)] {
        let (_, o) = usual(t);
        add(format!("{t:?} without sound"), t, vec![silent("a.mp4")], o, Options::default());
        add(format!("{t:?} of a song"), t, vec![snd("a.mp3")], o, Options::default());
    }
    add("JoinVideo one silent".into(), Tool::JoinVideo, vec![vid("a.mp4"), silent("b.mp4")], "/out/o.mp4", Options::default());
    add("Mp3 of a silent video".into(), Tool::ToAudio(AudioFormat::Mp3), vec![silent("a.mp4")], "/out/o.mp3", Options::default());
    let mut nodur = vid("a.mp4"); nodur.info.duration_s = None;
    add("Compress unknown length".into(), Tool::Compress, vec![nodur.clone()], "/out/o.mp4", Options::default());
    add("Fade unknown length".into(), Tool::Fade, vec![nodur], "/out/o.mkv", Options::default());
    add("Mp4 names with spaces and Hebrew".into(), mp4, vec![vid("-שיר 1.mkv")], "/out/שיר 1.mp4", Options::default());

    // Downloads.
    let dbase = serde_json::to_value(DownloadOptions::default()).unwrap();
    let mut dl: Vec<Value> = Vec::new();
    let mut d = |name: &str, url: &str, f: &dyn Fn(&mut DownloadOptions)| {
        let mut o = DownloadOptions::default(); f(&mut o);
        let r = crate::download::args(url, Path::new("/out"), Path::new("/ff/ffmpeg"), &o);
        let mut c = json!({ "name": name, "url": url, "outDir": "/out", "ffmpeg": "/ff/ffmpeg",
            "options": diff(&dbase, &serde_json::to_value(&o).unwrap()).unwrap_or(json!({})) });
        match r { Ok(a) => c["args"] = json!(a.iter().map(|x| x.to_string_lossy()).collect::<Vec<_>>()), Err(e) => c["error"] = json!(e) }
        dl.push(c);
    };
    let u = "https://example.com/v/1";
    d("default", u, &|_| {});
    for h in [2160, 1080, 720, 360] { d(&format!("max {h}"), u, &|o| o.max_height = Some(h)); }
    for c in [DownloadContainer::Mkv, DownloadContainer::Webm] { d(&format!("{c:?}"), u, &|o| o.container = c); }
    for a in [DownloadAudio::Mp3, DownloadAudio::M4a, DownloadAudio::Opus, DownloadAudio::Flac, DownloadAudio::Wav] { d(&format!("audio {a:?}"), u, &|o| { o.kind = DownloadKind::Audio; o.audio_format = a; }); }
    for k in [DownloadKind::Subtitles, DownloadKind::Thumbnail, DownloadKind::Metadata] { d(&format!("{k:?}"), u, &|o| o.kind = k); }
    d("playlist", u, &|o| o.playlist = true);
    d("playlist items", u, &|o| { o.playlist = true; o.playlist_items = "1:3,7".into(); });
    d("playlist items bad", u, &|o| { o.playlist = true; o.playlist_items = "1+2".into(); });
    d("subtitles", u, &|o| { o.subtitles = true; o.subtitle_langs = "en,he".into(); });
    d("clip", u, &|o| { o.clip = true; o.start_seconds = 10; o.end_seconds = Some(25); });
    d("clip backwards", u, &|o| { o.clip = true; o.start_seconds = 30; o.end_seconds = Some(25); });
    d("limit", u, &|o| o.rate_limit_kbps = Some(500));
    d("no cover no tags", u, &|o| { o.embed_thumbnail = false; o.embed_metadata = false; });
    d("not a web address", "file:///etc/passwd", &|_| {});
    d("option as address", "--exec=x", &|_| {});
    let key = json!({ "fmx": env!("CARGO_PKG_VERSION"), "defaults": base, "recipes": out, "downloads": dl });
    std::fs::write(std::env::var("KEY_OUT").unwrap(), serde_json::to_string_pretty(&key).unwrap()).unwrap();
}
