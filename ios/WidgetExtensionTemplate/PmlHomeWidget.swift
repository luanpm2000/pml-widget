import WidgetKit
import SwiftUI

struct PmlWidgetEntry: TimelineEntry {
    let date: Date
    let location: String
    let temp: String
    let emoji: String
    let condition: String
    let appearance: String
    let layoutStyle: String
    let brandText: String
    let showLunar: Bool
}

struct PmlProvider: TimelineProvider {
    private let appGroupId = "group.vn.pml.widget"

    func placeholder(in context: Context) -> PmlWidgetEntry {
        PmlWidgetEntry(
            date: Date(),
            location: "Hà Nội",
            temp: "26°",
            emoji: "⛅",
            condition: "Có mây",
            appearance: "liquidGlass",
            layoutStyle: "systemStats",
            brandText: "PML Widget",
            showLunar: true
        )
    }

    func getSnapshot(in context: Context, completion: @escaping (PmlWidgetEntry) -> Void) {
        completion(loadEntry(for: Date()))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<PmlWidgetEntry>) -> Void) {
        let now = Date()
        var entries: [PmlWidgetEntry] = []
        for offset in 0..<12 {
            let entryDate = Calendar.current.date(byAdding: .minute, value: offset * 5, to: now) ?? now
            entries.append(loadEntry(for: entryDate))
        }
        completion(Timeline(entries: entries, policy: .atEnd))
    }

    private func loadEntry(for date: Date) -> PmlWidgetEntry {
        let prefs = UserDefaults(suiteName: appGroupId)
        return PmlWidgetEntry(
            date: date,
            location: prefs?.string(forKey: "weather_location") ?? "Hà Nội",
            temp: prefs?.string(forKey: "weather_temp") ?? "--°",
            emoji: prefs?.string(forKey: "weather_emoji") ?? "⛅",
            condition: prefs?.string(forKey: "weather_condition") ?? "Ổn định",
            appearance: prefs?.string(forKey: "cfg_appearance") ?? "liquidGlass",
            layoutStyle: prefs?.string(forKey: "cfg_layoutStyle") ?? "systemStats",
            brandText: prefs?.string(forKey: "cfg_brandText") ?? "PML Widget",
            showLunar: prefs?.object(forKey: "cfg_showLunar") as? Bool ?? true
        )
    }
}

struct PmlHomeWidgetEntryView: View {
    var entry: PmlProvider.Entry

    var body: some View {
        let isLight = entry.appearance == "light"
        let fg: Color = isLight ? Color(red: 0.06, green: 0.09, blue: 0.16) : .white

        VStack(alignment: .leading, spacing: 6) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(entry.date, style: .time)
                        .font(.system(size: 30, weight: .heavy, design: .rounded))
                        .foregroundColor(fg)
                    Text(entry.date, format: .dateTime.weekday(.wide).day().month())
                        .font(.caption.bold())
                        .foregroundColor(fg.opacity(0.85))
                }
                Spacer()
                VStack(alignment: .trailing, spacing: 2) {
                    Text("\(entry.emoji) \(entry.temp)")
                        .font(.title3.bold())
                        .foregroundColor(fg)
                    Text(entry.location)
                        .font(.caption2)
                        .foregroundColor(fg.opacity(0.75))
                }
            }
            Spacer()
            HStack {
                Text(entry.brandText)
                    .font(.caption2.bold())
                    .foregroundColor(fg.opacity(0.8))
                Spacer()
                Text(entry.condition)
                    .font(.caption2)
                    .foregroundColor(fg.opacity(0.75))
            }
        }
        .padding(14)
        .containerBackground(for: .widget) {
            if entry.appearance == "light" {
                Color.white.opacity(0.92)
            } else if entry.appearance == "dark" {
                Color(red: 0.07, green: 0.09, blue: 0.15).opacity(0.92)
            } else {
                Rectangle().fill(.ultraThinMaterial)
            }
        }
    }
}

@main
struct PmlHomeWidget: Widget {
    let kind: String = "PmlHomeWidget"

    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: PmlProvider()) { entry in
            PmlHomeWidgetEntryView(entry: entry)
        }
        .configurationDisplayName("PML Widget")
        .description("Đồng hồ, Lịch Việt và Thời tiết chuẩn Việt Nam.")
        .supportedFamilies([.systemMedium, .systemLarge])
    }
}
