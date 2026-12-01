package com.batstate.triketrack.ui.support

import android.app.Activity
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.batstate.triketrack.ui.theme.Tk
import com.batstate.triketrack.ui.theme.Gold
import com.batstate.triketrack.ui.theme.GoldDeep
import com.batstate.triketrack.ui.theme.GoldSoft
import com.batstate.triketrack.ui.theme.Gray100
import com.batstate.triketrack.ui.theme.Gray200
import com.batstate.triketrack.ui.theme.Gray500
import com.batstate.triketrack.ui.theme.Gray600
import com.batstate.triketrack.ui.theme.Ink900
import com.batstate.triketrack.ui.theme.Nunito
import com.batstate.triketrack.ui.theme.PaytoneOne
import com.batstate.triketrack.ui.theme.Teal
import com.batstate.triketrack.ui.theme.TealSoft
import com.batstate.triketrack.ui.theme.TrikeIcons
import com.batstate.triketrack.ui.theme.White

/** Last revision date shown on the legal pages. Update when the text changes. */
private const val LEGAL_UPDATED = "December 1, 2026"

/* ───────────────────────────── Help & FAQ ───────────────────────────── */

private data class Faq(val question: String, val answer: String)

private val passengerFaqs = listOf(
    Faq(
        "How do I book a tricycle?",
        "On Home, pick a saved pickup spot, then tap Request ride. Set your drop-off by moving the map pin or searching an address, choose the number of passengers, then confirm. We'll look for verified riders near your pickup."
    ),
    Faq(
        "How much is the fare?",
        "Regular trips are ₱15 per passenger for the first 2 km (₱12 for students and seniors), plus ₱5 per passenger for every extra kilometer. Special trips start at ₱80 for up to 3 passengers, plus ₱10 per extra kilometer. Heavy load adds ₱9. You see the exact fare before you confirm."
    ),
    Faq(
        "How do I pay?",
        "Pay the rider in cash when you arrive. The amount shown in the app is the full fare."
    ),
    Faq(
        "No rider accepted my request. What now?",
        "Requests stay open for a short time. If nobody accepts, you'll return to Home and can request again. Busy hours and rain can make this take longer."
    ),
    Faq(
        "Can I cancel a ride?",
        "Yes. You can cancel while we're still looking for a rider, or after a rider accepts and before you are picked up. Please cancel early so the rider can take another passenger."
    ),
    Faq(
        "What are saved pickup spots?",
        "Places you ride from often, like your dorm or a gate. Add, edit or set a default spot in Profile → Saved pickup spots."
    ),
    Faq(
        "Where is the service area?",
        "Pickup and drop-off must both be inside Batangas City."
    )
)

private val riderFaqs = listOf(
    Faq(
        "Why can't I go on duty?",
        "New rider accounts must be verified by the TrikeTrack admin first. Make sure your plate number is correct in Profile. Location permission is also required."
    ),
    Faq(
        "How do I receive pickup requests?",
        "Go on duty and keep the app open. Requests within about 3 km of your location appear on Home. Tap Accept to take one. If another rider accepts first, the request disappears."
    ),
    Faq(
        "What do I do after accepting?",
        "Head to the pickup point, tap I've arrived, then I've picked them up once the passenger is on board, and Complete trip at the drop-off. Collect the fare in cash."
    ),
    Faq(
        "The passenger didn't show up.",
        "After you mark Arrived, wait at least 2 minutes. Then you can tap Can't find the passenger? to mark the trip as a no-show."
    ),
    Faq(
        "How are my earnings computed?",
        "Your earnings are the fares of completed trips minus the ₱2 platform fee per trip. See Today, Weekly and Monthly totals in Earnings."
    ),
    Faq(
        "I forgot my password.",
        "Rider accounts made with a mobile number can't reset by SMS yet. Contact the TrikeTrack admin to reset your password."
    )
)

private val commonFaqs = listOf(
    Faq(
        "How do I change my name or phone number?",
        "Go to Profile and tap your details to edit them."
    ),
    Faq(
        "How do I stay signed in?",
        "Leave Remember me ticked when you log in. The app will open straight to your home screen until you log out."
    ),
    Faq(
        "How do I contact support?",
        "Message the TrikeTrack team through the official BatStateU / GCH TrikeTrack page, or approach the TrikeTrack admin on campus. Include your registered name and the date and time of the trip."
    )
)

@Composable
fun HelpFaqScreen(role: String, onBack: () -> Unit) {
    val isRider = role == "rider"
    val accent = if (isRider) GoldDeep else Teal
    val soft = if (isRider) Tk.goldSoft else Tk.tealSoft
    InfoPageScaffold(
        title = "Help & FAQ",
        subtitle = if (isRider) "Answers for TrikeTrack riders" else "Answers for TrikeTrack passengers",
        onBack = onBack
    ) {
        SectionTitle(if (isRider) "Riding with TrikeTrack" else "Booking a ride")
        (if (isRider) riderFaqs else passengerFaqs).forEach { FaqItem(it, accent) }
        Spacer(Modifier.height(8.dp))
        SectionTitle("Account")
        commonFaqs.forEach { FaqItem(it, accent) }
        Spacer(Modifier.height(8.dp))
        NoteCard(
            background = soft,
            title = "In an emergency",
            body = "Call 911 for police, fire or medical emergencies. TrikeTrack is not an emergency service."
        )
    }
}

@Composable
private fun FaqItem(faq: Faq, accent: Color) {
    var open by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Tk.card, RoundedCornerShape(16.dp))
            .border(1.dp, Tk.line, RoundedCornerShape(16.dp))
            .clickable { open = !open }
            .animateContentSize()
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                faq.question,
                color = Tk.ink,
                fontFamily = PaytoneOne,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                modifier = Modifier.weight(1f)
            )
            Icon(
                TrikeIcons.ChevronDown,
                contentDescription = if (open) "Collapse" else "Expand",
                tint = accent,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(if (open) 180f else 0f)
            )
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            Body(faq.answer)
        }
    }
}

/* ─────────────────────────── Privacy & safety ─────────────────────────── */

@Composable
fun PrivacySafetyScreen(
    role: String,
    onBack: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    val isRider = role == "rider"
    val soft = if (isRider) Tk.goldSoft else Tk.tealSoft
    val accent = if (isRider) GoldDeep else Teal
    InfoPageScaffold(
        title = "Privacy & safety",
        subtitle = "How TrikeTrack keeps you and your information safe",
        onBack = onBack
    ) {
        SectionTitle("Ride safety")
        if (isRider) {
            Bullet("Only verified riders can go on duty and accept requests.")
            Bullet("Confirm the passenger's name before starting the trip.")
            Bullet("Don't use your phone while driving. Pull over to tap buttons in the app.")
            Bullet("Follow the passenger limit for your tricycle and the special-trip rule of 3 passengers.")
            Bullet("If a passenger makes you feel unsafe, end the trip in a public, well-lit place and report it.")
        } else {
            Bullet("Before boarding, check that the plate number and body number match the ones shown in the app.")
            Bullet("Only ride with verified TrikeTrack riders shown in the app.")
            Bullet("Share your trip details with a friend or family member when riding at night.")
            Bullet("Sit inside the sidecar and keep the fare ready in cash.")
            Bullet("If something feels wrong, ask to stop in a public, well-lit place.")
        }
        NoteCard(
            background = soft,
            title = "Emergency",
            body = "Call 911 right away for police, fire or medical help."
        )

        Spacer(Modifier.height(8.dp))
        SectionTitle("Who can see your information")
        if (isRider) {
            Bullet("While you're on duty, passengers see your name, plate number, body number and live location on the map.")
            Bullet("Your assigned passenger sees your phone number so they can call you about the pickup.")
            Bullet("When you go off duty, your live location is no longer shown.")
            Bullet("Your license details are visible only to the TrikeTrack admin.")
        } else {
            Bullet("Your exact location is never tracked. Only the pickup and drop-off points you choose are shared.")
            Bullet("Riders near your pickup see your name and pickup point while your request is open.")
            Bullet("Your assigned rider sees your name and phone number for that trip.")
            Bullet("Your ride history is visible only to you, the rider of each trip and the admin.")
        }

        Spacer(Modifier.height(8.dp))
        SectionTitle("Your controls")
        if (isRider) {
            Bullet("Turn Share live location or request sound alerts on or off in Profile.")
            Bullet("Go off duty any time you're not accepting rides.")
        } else {
            Bullet("Delete saved pickup spots you no longer use.")
            Bullet("Check the bell on Home for updates about your rides.")
        }
        Bullet("Log out on shared phones. If Remember me is ticked, the app stays signed in.")

        Spacer(Modifier.height(8.dp))
        SectionTitle("Read more")
        LinkRow("Terms & Conditions", accent, onOpenTerms)
        LinkRow("Privacy & Security", accent, onOpenPrivacyPolicy)
    }
}

/* ─────────────────────────── Terms & Conditions ─────────────────────────── */

@Composable
fun TermsScreen(onBack: () -> Unit) {
    InfoPageScaffold(
        title = "Terms & Conditions",
        subtitle = "Last updated $LEGAL_UPDATED",
        onBack = onBack
    ) {
        LegalSection(
            "1. About TrikeTrack",
            "TrikeTrack is an app that connects passengers with tricycle riders around GCH / BatStateU Alangilan and Batangas City. TrikeTrack does not own or operate tricycles. Riders are independent operators and are responsible for their own vehicles, permits and conduct."
        )
        LegalSection(
            "2. Your account",
            "You must give accurate information when you sign up and keep your password private. You are responsible for activity on your account. One person may hold one account. We may suspend accounts that give false details or misuse the app."
        )
        LegalSection(
            "3. Booking and cancelling rides",
            "A request is sent to verified riders near your pickup point. A ride is confirmed only when a rider accepts it. Passengers may cancel before pickup. Riders may mark a no-show after waiting at least 2 minutes at the pickup point. Repeated cancellations or no-shows may lead to account restrictions."
        )
        LegalSection(
            "4. Fares and payment",
            "Fares are computed by the app from distance, number of passengers, trip type and heavy load, and are shown before you confirm. Discounted fares apply to verified students and seniors. Fares are paid in cash directly to the rider. A ₱2 platform fee per completed trip is deducted from the rider's earnings, not added to the passenger's fare."
        )
        LegalSection(
            "5. Rider responsibilities",
            "Riders must be verified by the TrikeTrack admin, hold a valid license and franchise, follow traffic laws and local ordinances, keep within passenger limits and treat passengers with respect. Riders must only go on duty when actually available to accept rides."
        )
        LegalSection(
            "6. Passenger responsibilities",
            "Passengers must be at the pickup point on time, give the correct number of passengers and declare heavy loads, pay the shown fare, and treat riders with respect. Illegal or dangerous items are not allowed."
        )
        LegalSection(
            "7. Acceptable use",
            "Do not use TrikeTrack to harass anyone, make fake requests, collect other users' personal information, or interfere with the app or its servers."
        )
        LegalSection(
            "8. Service availability",
            "TrikeTrack is provided as is. Maps, locations, estimated times and weather may be inaccurate, and the service may be unavailable at times. We are not liable for delays, missed rides, or loss or damage arising from trips arranged through the app, to the extent allowed by law."
        )
        LegalSection(
            "9. Changes to these terms",
            "We may update these terms. The date at the top shows the latest version. Continuing to use the app after a change means you accept the updated terms."
        )
        LegalSection(
            "10. Contact",
            "For questions about these terms, contact the TrikeTrack team through the official BatStateU / GCH TrikeTrack page."
        )
    }
}

/* ─────────────────────────── Privacy & Security ─────────────────────────── */

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    InfoPageScaffold(
        title = "Privacy & Security",
        subtitle = "Last updated $LEGAL_UPDATED",
        onBack = onBack
    ) {
        LegalSection(
            "1. Information we collect",
            "Account details: full name, email address (passengers), mobile number, and role. Riders also provide plate number, body number and license details for verification. Ride details: pickup and drop-off points, passengers, fare, status and timestamps. Rider location: while on duty, the rider's live GPS position. App settings: your location-sharing and sound alert choices, and saved pickup spots."
        )
        LegalSection(
            "2. How we use it",
            "To match passengers with nearby riders, show ride status and rider location during a trip, compute fares, show ride history and rider earnings, verify riders, keep the service safe, and fix problems."
        )
        LegalSection(
            "3. Location",
            "Passenger location is not tracked. Only the pickup and drop-off points you choose are saved. Rider location is shared only while on duty and Share live location is on."
        )
        LegalSection(
            "4. Who we share it with",
            "Your assigned rider or passenger sees the details needed for the trip, such as name, phone number and pickup point. The TrikeTrack admin can see account and ride records to verify riders and handle reports. We do not sell your information. Data is stored with our backend provider, Supabase, and map tiles come from OpenStreetMap."
        )
        LegalSection(
            "5. Security",
            "Your password is never stored in plain text. Connections to our servers are encrypted (HTTPS). Database rules limit each user to the records they are allowed to see. Keep your password private and log out on shared phones."
        )
        LegalSection(
            "6. How long we keep it",
            "We keep account and ride records while your account is active and as needed for safety reports and earnings records."
        )
        LegalSection(
            "7. Your rights",
            "Under the Philippine Data Privacy Act of 2012 (RA 10173), you may ask to access, correct or delete your personal information, or object to its processing. You can edit your name and phone number in Profile. For other requests, contact the TrikeTrack team."
        )
        LegalSection(
            "8. Children",
            "TrikeTrack is meant for students and adults who can legally agree to these terms. If you are under 18, use the app with a parent's or guardian's permission."
        )
        LegalSection(
            "9. Changes",
            "We may update this policy. The date at the top shows the latest version."
        )
        LegalSection(
            "10. Contact",
            "For privacy questions or requests, contact the TrikeTrack team through the official BatStateU / GCH TrikeTrack page."
        )
    }
}

/* ───────────────────────────── Shared pieces ───────────────────────────── */

@Composable
private fun InfoPageScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val view = LocalView.current
    val darkUi = Tk.isDark
    DisposableEffect(darkUi) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkUi
        onDispose { controller.isAppearanceLightStatusBars = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Tk.soft)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Tk.card, CircleShape)
                .clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(TrikeIcons.ChevronLeft, "Back", tint = Tk.ink, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(title, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 26.sp, lineHeight = 32.sp)
        Text(subtitle, color = Tk.sub, fontFamily = Nunito, fontSize = 14.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        color = Tk.muted,
        fontFamily = PaytoneOne,
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
    )
}

@Composable
private fun Body(text: String) {
    Text(text, color = Tk.sub, fontFamily = Nunito, fontSize = 14.sp, lineHeight = 21.sp)
}

@Composable
private fun Bullet(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Tk.card, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .padding(top = 7.dp)
                .size(6.dp)
                .background(Gold, CircleShape)
        )
        Text(text, color = Tk.ink, fontFamily = Nunito, fontSize = 14.sp, lineHeight = 20.sp)
    }
}

@Composable
private fun NoteCard(background: Color, title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(background, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp)
        Body(body)
    }
}

@Composable
private fun LegalSection(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Tk.card, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 15.sp)
        Body(body)
    }
}

@Composable
private fun LinkRow(label: String, accent: Color, onClick: () -> Unit, icon: ImageVector = TrikeIcons.ChevronRight) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Tk.card, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Tk.ink, fontFamily = PaytoneOne, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
    }
}
