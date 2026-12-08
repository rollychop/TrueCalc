package com.brohit.truecalc.ui.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Money
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Scale
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import com.brohit.truecalc.common.TextSearch
import com.brohit.truecalc.ui.navigation.Route
import com.brohit.truecalc.ui.screens.compund_interest.CalculationType
import com.brohit.truecalc.ui.theme.LocalTcColors
import kotlinx.serialization.json.Json

/** Which muted theme tint a category's glyph tiles use (see [categoryColors]). */
enum class CategoryAccent { Ink, Sage, Neutral, Signal, Slate }

enum class ToolCategory(val title: String, val icon: ImageVector, val accent: CategoryAccent) {
    Finance("Finance", Icons.Rounded.AccountBalanceWallet, CategoryAccent.Ink),
    Health("Health", Icons.Rounded.MonitorHeart, CategoryAccent.Sage),
    Everyday("Everyday", Icons.Rounded.Calculate, CategoryAccent.Neutral),
    Convert("Convert", Icons.Rounded.SwapHoriz, CategoryAccent.Signal),
    Math("Math", Icons.Rounded.Functions, CategoryAccent.Slate),
}

/** Strength of a tint washed over the panel colour for a glyph tile container. */
private const val TINT_ALPHA = 0.22f

/**
 * Container and content colours for a category's glyph tile, from theme tokens. Muted on
 * purpose: finance is an ink-ish container, health sage, everyday neutral, convert a pale signal
 * wash. Returns `container to content`.
 */
@Composable
@ReadOnlyComposable
fun categoryColors(category: ToolCategory): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val tc = LocalTcColors.current
    return when (category.accent) {
        CategoryAccent.Ink -> scheme.primaryContainer to scheme.onPrimaryContainer
        CategoryAccent.Sage -> tc.chartSage.copy(alpha = TINT_ALPHA).compositeOver(tc.panel) to tc.chartSage
        CategoryAccent.Neutral -> scheme.surfaceContainerHigh to scheme.onSurfaceVariant
        CategoryAccent.Signal -> tc.signal.copy(alpha = TINT_ALPHA).compositeOver(tc.panel) to scheme.onSurface
        CategoryAccent.Slate -> tc.chartSlate.copy(alpha = TINT_ALPHA).compositeOver(tc.panel) to tc.chartSlate
    }
}

/**
 * Stronger accent and its "on" colour for a category (e.g. a small category icon), from theme
 * tokens. Returns `accent to onAccent`.
 */
@Composable
@ReadOnlyComposable
fun categoryAccentColors(category: ToolCategory): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val tc = LocalTcColors.current
    return when (category.accent) {
        CategoryAccent.Ink -> scheme.primary to scheme.onPrimary
        CategoryAccent.Sage -> tc.chartSage to tc.panel
        CategoryAccent.Neutral -> scheme.onSurfaceVariant to scheme.surface
        CategoryAccent.Signal -> tc.signal to tc.onSignal
        CategoryAccent.Slate -> tc.chartSlate to tc.panel
    }
}

/**
 * One tool in the app.
 *
 * @param id stable identifier; never change it once shipped (future favourites / assistant
 *   `tools.json` key on it).
 * @param route navigation target without restoration state.
 */
data class ToolSpec(
    val id: String,
    val name: String,
    val description: String,
    val category: ToolCategory,
    val icon: ImageVector,
    val route: Route,
    val keywords: List<String> = emptyList(),
    val isNew: Boolean = false,
) {
    /**
     * The route serialised as `Json.encodeToString<Route>(route)`: the key favourites, tool usage
     * and history use in Room (e.g. `{"type":"EmiCalculator"}`). Never change this format, or
     * existing pins and history stop matching.
     */
    val routeKey: String get() = Json.encodeToString(Route.serializer(), route)
}

/**
 * Whether this route points to the same tool as [other], ignoring restoration state.
 * CompoundInterest backs several tools, so its calculationType is part of the identity.
 */
fun Route.isSameTool(other: Route): Boolean {
    if (this::class != other::class) return false
    if (this is Route.Calculator.CompoundInterest && other is Route.Calculator.CompoundInterest) {
        return calculationType == other.calculationType
    }
    return true
}

/** Single source of truth for the tool list (Home, Search, Favourites, History labels…). */
object ToolRegistry {

    val all: List<ToolSpec> = listOf(
        ToolSpec(
            id = "emi",
            name = "EMI Calculator",
            description = "Monthly installment, total interest and payment for a loan",
            category = ToolCategory.Finance,
            icon = Icons.Rounded.AttachMoney,
            route = Route.Calculator.Emi(),
            keywords = listOf(
                "loan", "home loan", "car loan", "personal loan", "mortgage", "installment",
                "instalment", "equated monthly installment", "processing fee", "repayment",
            ),
        ),
        ToolSpec(
            id = "compound_interest",
            name = "Compound Interest",
            description = "Growth of a lump sum with interest compounded over time",
            category = ToolCategory.Finance,
            icon = Icons.Rounded.MonetizationOn,
            route = Route.Calculator.CompoundInterest(calculationType = CalculationType.COMPOUND),
            keywords = listOf("ci", "investment", "growth", "lumpsum", "lump sum", "returns", "savings"),
        ),
        ToolSpec(
            id = "simple_interest",
            name = "Simple Interest",
            description = "Flat interest on a principal for a period",
            category = ToolCategory.Finance,
            icon = Icons.Rounded.Money,
            route = Route.Calculator.CompoundInterest(calculationType = CalculationType.SIMPLE),
            keywords = listOf("si", "flat interest", "principal rate time", "borrow", "lend"),
        ),
        ToolSpec(
            id = "fixed_deposit",
            name = "Fixed Deposit",
            description = "FD maturity amount and interest earned",
            category = ToolCategory.Finance,
            icon = Icons.Rounded.Savings,
            route = Route.Calculator.CompoundInterest(calculationType = CalculationType.FIXED),
            keywords = listOf("fd", "bank deposit", "term deposit", "maturity", "savings", "bank"),
        ),
        ToolSpec(
            id = "recurring_deposit",
            name = "Recurring Deposit",
            description = "Maturity of regular monthly (or other) deposits",
            category = ToolCategory.Finance,
            icon = Icons.Rounded.Timeline,
            route = Route.Calculator.RecurringDeposit(),
            keywords = listOf("rd", "monthly deposit", "recurring", "maturity", "savings", "post office"),
        ),
        ToolSpec(
            id = "sip",
            name = "SIP Calculator",
            description = "Mutual fund SIP, step-up SIP or lumpsum: future value and gains",
            category = ToolCategory.Finance,
            icon = Icons.AutoMirrored.Rounded.TrendingUp,
            route = Route.Calculator.Sip(),
            keywords = listOf(
                "systematic investment plan", "mutual fund", "mf", "step up sip", "step-up",
                "top up sip", "lumpsum", "lump sum", "one time investment", "wealth", "returns",
                "equity", "index fund", "elss", "investment", "corpus",
            ),
            isNew = true,
        ),
        ToolSpec(
            id = "bmi",
            name = "BMI Calculator",
            description = "Body Mass Index from weight and height",
            category = ToolCategory.Health,
            icon = Icons.Rounded.Accessibility,
            route = Route.Calculator.Bmi(),
            keywords = listOf("body mass index", "weight", "height", "obesity", "overweight", "fitness"),
        ),
        ToolSpec(
            id = "calories",
            name = "Calorie Calculator",
            description = "Daily calorie needs (BMR and activity)",
            category = ToolCategory.Health,
            icon = Icons.Rounded.Restaurant,
            route = Route.Calculator.Calorie(),
            keywords = listOf("calories", "kcal", "bmr", "tdee", "diet", "metabolism", "energy"),
        ),
        ToolSpec(
            id = "ideal_weight",
            name = "Ideal Weight Calculator",
            description = "Healthy body weight for your height",
            category = ToolCategory.Health,
            icon = Icons.Rounded.Scale,
            route = Route.Calculator.IdealWeight(),
            keywords = listOf("ideal body weight", "ibw", "healthy weight", "target weight", "devine"),
        ),

        // ---- Everyday ----
        ToolSpec(
            id = "calculator",
            name = "Calculator",
            description = "Basic and scientific calculator with a tape of recent results",
            category = ToolCategory.Everyday,
            icon = Icons.Rounded.Calculate,
            route = Route.Calculator.Basic(),
            keywords = listOf(
                "basic calculator", "scientific calculator", "arithmetic", "add", "subtract",
                "multiply", "divide", "plus", "minus", "sin", "cos", "tan", "log", "ln",
                "square root", "power", "factorial", "pi", "math", "maths", "sum",
            ),
            isNew = true,
        ),
        ToolSpec(
            id = "percentage",
            name = "Percentage",
            description = "X% of Y, what percent, % change and adding or removing a percentage",
            category = ToolCategory.Everyday,
            icon = Icons.Rounded.Percent,
            route = Route.Calculator.Percentage(),
            keywords = listOf(
                "percent", "%", "percent of", "what percent", "percentage change", "increase",
                "decrease", "growth", "marks", "hike", "increment", "ratio",
            ),
        ),
        ToolSpec(
            id = "discount",
            name = "Discount",
            description = "Final price and savings, with stacked and flat discounts",
            category = ToolCategory.Everyday,
            icon = Icons.Rounded.LocalOffer,
            route = Route.Calculator.Discount(),
            keywords = listOf(
                "sale", "offer", "off", "% off", "price after discount", "savings", "shopping",
                "coupon", "deal", "markdown", "extra discount", "mrp",
            ),
        ),
        ToolSpec(
            id = "gst",
            name = "GST Calculator",
            description = "Add or remove GST with the CGST and SGST split",
            category = ToolCategory.Everyday,
            icon = Icons.Rounded.Receipt,
            route = Route.Calculator.Gst(),
            keywords = listOf(
                "goods and services tax", "tax", "cgst", "sgst", "igst", "invoice", "inclusive",
                "exclusive", "18%", "gst inclusive", "gst exclusive", "bill", "vat", "gst 2.0",
            ),
            isNew = true,
        ),
        ToolSpec(
            id = "split_bill",
            name = "Split Bill & Tip",
            description = "Share a bill between friends, with tip and round-up",
            category = ToolCategory.Everyday,
            icon = Icons.Rounded.Groups,
            route = Route.Calculator.SplitBill(),
            keywords = listOf(
                "split", "tip", "restaurant", "dinner", "share bill", "per person", "friends",
                "gratuity", "service charge", "divide bill", "party",
            ),
        ),
        ToolSpec(
            id = "age",
            name = "Age Calculator",
            description = "Exact age in years, months and days, and your next birthday",
            category = ToolCategory.Everyday,
            icon = Icons.Rounded.Cake,
            route = Route.Calculator.Age(),
            keywords = listOf(
                "age", "birthday", "date of birth", "dob", "how old", "born", "years old",
                "next birthday", "eligibility",
            ),
        ),
        ToolSpec(
            id = "date_calc",
            name = "Date Calculator",
            description = "Days between dates, working days, and adding or subtracting days",
            category = ToolCategory.Everyday,
            icon = Icons.Rounded.DateRange,
            route = Route.Calculator.DateCalc(),
            keywords = listOf(
                "days between", "date difference", "working days", "business days", "add days",
                "subtract days", "notice period", "due date", "countdown", "weeks", "months",
                "calendar", "deadline",
            ),
        ),

        // ---- Convert ----
        ToolSpec(
            id = "unit_converter",
            name = "Unit Converter",
            description = "Length, weight, temperature, area, volume, speed, data and time",
            category = ToolCategory.Convert,
            icon = Icons.Rounded.Straighten,
            route = Route.Calculator.UnitConverter(),
            keywords = listOf(
                "convert", "conversion", "units", "length", "weight", "temperature", "area",
                "volume", "speed", "data", "time", "km to miles", "kg to lb", "celsius",
                "fahrenheit", "feet", "inch", "metre", "meter", "sq ft", "gaj", "bigha", "acre",
                "hectare", "litre", "gallon", "mb", "gb", "guntha", "cent",
            ),
            isNew = true,
        ),
    )

    private val byIdMap: Map<String, ToolSpec> = all.associateBy { it.id }

    init {
        require(byIdMap.size == all.size) { "Duplicate ToolSpec id in ToolRegistry" }
    }

    fun byId(id: String): ToolSpec? = byIdMap[id]

    /** Tool for a route, ignoring restoration state; CompoundInterest variants are distinct. */
    fun forRoute(route: Route): ToolSpec? = all.firstOrNull { it.route.isSameTool(route) }

    /**
     * Tool for a stored route key (route JSON from favourites, usage or history), or null if it
     * can't be decoded or no longer maps to a registered tool.
     */
    fun forRouteKey(routeKey: String): ToolSpec? {
        val route = try {
            Json.decodeFromString(Route.serializer(), routeKey)
        } catch (_: Exception) {
            return null
        }
        return forRoute(route)
    }

    /**
     * Resolves stored route keys to tools, in order, dropping unknown keys and duplicates of the
     * same tool, and keeping at most [limit].
     */
    fun forRouteKeys(routeKeys: List<String>, limit: Int = Int.MAX_VALUE): List<ToolSpec> =
        routeKeys.asSequence()
            .mapNotNull { forRouteKey(it) }
            .distinctBy { it.id }
            .take(limit)
            .toList()

    /** Category for a stable key ([ToolCategory.name], e.g. "Finance"), or null. */
    fun categoryForKey(key: String): ToolCategory? = ToolCategory.entries.firstOrNull { it.name == key }

    /** Tools in [category], in registry order. */
    fun inCategory(category: ToolCategory): List<ToolSpec> = all.filter { it.category == category }

    /** Tools grouped by category, in [ToolCategory] order; empty categories are omitted. */
    fun byCategory(): Map<ToolCategory, List<ToolSpec>> =
        ToolCategory.entries
            .associateWith { category -> all.filter { it.category == category } }
            .filterValues { it.isNotEmpty() }

    /** Case-insensitive search over name, keywords and description, best match first. */
    fun search(query: String): List<ToolSpec> = TextSearch.rank(
        items = all,
        query = query,
        name = { it.name },
        keywords = { it.keywords },
        description = { it.description },
    )
}
