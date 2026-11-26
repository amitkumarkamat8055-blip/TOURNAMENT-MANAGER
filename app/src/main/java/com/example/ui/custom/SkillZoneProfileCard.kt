package com.example.ui.custom

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.CustomProfile
import com.example.data.model.formatMatchDisplayDate
import com.example.ui.theme.AlertRed
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.TrophyGold

@Composable
fun SkillZoneProfileCard(
  profile: CustomProfile,
  onJoinClick: () -> Unit,
  onSubmit: (() -> Unit)? = null,
  onEdit: (() -> Unit)? = null,
  onDelete: (() -> Unit)? = null,
  onViewCandidatesClick: (() -> Unit)? = null,
  onSendCredentialsClick: (() -> Unit)? = null,
  isJoined: Boolean = false,
  isOwnRoom: Boolean = false,
  isHostUser: Boolean = false,
  isAdmin: Boolean = false,
  isExpired: Boolean = false,
  candidateCountBadge: Int = 0,
  acceptedCandidateName: String? = null,
  hasSubmittedResult: Boolean = false,
  hasSubmittedReport: Boolean = false,
  onAdminViewCandidates: (() -> Unit)? = null,
  onAdminViewResultsAndReports: (() -> Unit)? = null,
  nowMillis: Long = System.currentTimeMillis(),
  modifier: Modifier = Modifier
) {
  val dayDisplay = formatMatchDisplayDate(profile.day, nowMillis).ifBlank { profile.day }
  val timeDisplay = profile.time.ifBlank { "TBA" }
  val clipboardManager = LocalClipboardManager.current
  val context = LocalContext.current

  val gameLabel = profile.game.ifBlank { "Guild Test" }
  val levelDisplay = profile.level.ifBlank { "51" }
  val hostUidDisplay = profile.uid.ifBlank { profile.hostGameUid.ifBlank { profile.hostUid } }

  val effectiveCandidates = maxOf(profile.candidateCount, candidateCountBadge)
  val isCandidateLimitReached = effectiveCandidates >= 7
  val isRoomLocked = isCandidateLimitReached
  val buttonEnabled = !isJoined && !isRoomLocked

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .clickable { onJoinClick() }
      .testTag("skill_zone_card_${profile.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surface
    ),
    border = BorderStroke(
      width = 1.dp,
      color = when {
        isExpired -> AlertRed.copy(alpha = 0.55f)
        isJoined -> SuccessGreen.copy(alpha = 0.6f)
        else -> ElectricIndigo.copy(alpha = 0.42f)
      }
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // 1. TOP PHOTO BANNER (Distinct header with schedule & slot chips, no entry fees)
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(92.dp)
          .background(
            Brush.linearGradient(
              colors = listOf(
                Color(0xFF171B3A),
                Color(0xFF282E63),
                Color(0xFF132634)
              )
            )
          )
      ) {
        if (profile.imageUrl.isNotBlank()) {
          AsyncImage(
            model = profile.imageUrl,
            contentDescription = "${profile.name} banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
          )
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    Color.Black.copy(alpha = 0.3f),
                    Color.Black.copy(alpha = 0.72f)
                  )
                )
              )
          )
        } else {
          Icon(
            imageVector = Icons.Default.MilitaryTech,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.08f),
            modifier = Modifier
              .size(86.dp)
              .align(Alignment.BottomEnd)
              .padding(end = 10.dp, bottom = 2.dp)
          )
        }

        Column(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.SpaceBetween
        ) {
          // Top Banner Bar: SKILL ZONE + HOST badge | EXPIRED + Edit/Delete
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              modifier = Modifier.weight(1f, fill = false)
            ) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = ElectricIndigo.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                  Icon(
                    imageVector = Icons.Default.MilitaryTech,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp)
                  )
                  Spacer(modifier = Modifier.width(3.dp))
                  Text(
                    text = "SKILL ZONE",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Black,
                      fontSize = 9.5.sp,
                      letterSpacing = 0.4.sp
                    ),
                    color = Color.White
                  )
                }
              }

              if (isOwnRoom && isHostUser && !isAdmin) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = SuccessGreen.copy(alpha = 0.28f),
                  border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.65f))
                ) {
                  Text(
                    text = "HOST: YOU",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.Bold,
                      fontSize = 9.5.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                  )
                }
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
              if (isExpired) {
                Surface(
                  color = AlertRed.copy(alpha = 0.9f),
                  shape = RoundedCornerShape(8.dp)
                ) {
                  Text(
                    text = "EXPIRED",
                    style = MaterialTheme.typography.labelSmall.copy(
                      fontWeight = FontWeight.ExtraBold,
                      fontSize = 9.5.sp
                    ),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                  )
                }
              }
              if ((isOwnRoom || isAdmin) && (onEdit != null || onDelete != null)) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = Color.Black.copy(alpha = 0.65f),
                  border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 1.dp)
                  ) {
                    if (onEdit != null) {
                      IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(26.dp)
                      ) {
                        Icon(
                          imageVector = Icons.Default.Edit,
                          contentDescription = "Edit",
                          tint = Color.White,
                          modifier = Modifier.size(14.dp)
                        )
                      }
                    }
                    if (onDelete != null) {
                      IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(26.dp)
                      ) {
                        Icon(
                          imageVector = Icons.Default.Delete,
                          contentDescription = "Delete",
                          tint = AlertRed,
                          modifier = Modifier.size(14.dp)
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          // Bottom Banner Bar: Schedule pill (left) + Candidates pill (right)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color.Black.copy(alpha = 0.52f),
              border = BorderStroke(0.5.dp, (if (isExpired) AlertRed else SuccessGreen).copy(alpha = 0.45f))
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Schedule,
                  contentDescription = null,
                  tint = if (isExpired) AlertRed else TrophyGold,
                  modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "$dayDisplay  •  $timeDisplay",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                  ),
                  color = Color.White,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }

            Surface(
              shape = RoundedCornerShape(8.dp),
              color = Color.Black.copy(alpha = 0.52f),
              border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f))
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
              ) {
                Icon(
                  imageVector = Icons.Default.Groups,
                  contentDescription = null,
                  tint = if (isCandidateLimitReached) AlertRed else NeonCyan,
                  modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                  text = "$effectiveCandidates/7",
                  style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                  ),
                  color = if (isCandidateLimitReached) AlertRed else Color.White
                )
              }
            }
          }
        }
      }

      // 2. DISTINCT SKILL ZONE BODY (Profile Identity + Game/Gun Strip + Full Description + Action)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        // Row A: Profile Name & Host UID (left) + Prominent Min Level Badge (right)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically
        ) {
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
          ) {
            Text(
              text = profile.name.ifBlank { gameLabel }.uppercase(),
              style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp
              ),
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )

            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable {
                  clipboardManager.setText(AnnotatedString(hostUidDisplay))
                  android.widget.Toast.makeText(context, "Host UID copied", android.widget.Toast.LENGTH_SHORT).show()
                }
                .padding(vertical = 2.dp)
            ) {
              Text(
                text = "Host UID: $hostUidDisplay",
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontWeight = FontWeight.SemiBold,
                  fontSize = 13.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy Host UID",
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary
              )
            }

            if (isAdmin) {
              val hostDisplayName = profile.hostActualName.ifBlank { profile.name }
              val hostPhoneOrEmail = profile.hostPhone.ifBlank { profile.hostEmail }
              if (hostDisplayName.isNotBlank() || hostPhoneOrEmail.isNotBlank()) {
                Text(
                  text = listOfNotNull("Host: $hostDisplayName", hostPhoneOrEmail.takeIf { it.isNotBlank() }).joinToString(" • "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis
                )
              }
            }
          }

          Spacer(modifier = Modifier.width(10.dp))

          // Prominent Min Level Pill
          Surface(
            color = ElectricIndigo.copy(alpha = 0.16f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.45f))
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
              Text(
                text = "MIN LV",
                style = MaterialTheme.typography.labelSmall.copy(
                  fontWeight = FontWeight.Bold,
                  fontSize = 9.sp,
                  letterSpacing = 0.5.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = "LV $levelDisplay",
                style = MaterialTheme.typography.titleSmall.copy(
                  fontWeight = FontWeight.ExtraBold,
                  fontSize = 14.sp
                ),
                color = ElectricIndigo
              )
            }
          }
        }

        // Row B: Game & Gun Trial Bar (NO Entry Fees)
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
          modifier = Modifier.fillMaxWidth()
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f)
            ) {
              Icon(
                imageVector = Icons.Default.SportsEsports,
                contentDescription = null,
                tint = TrophyGold,
                modifier = Modifier.size(16.dp)
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Game: ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
              )
              Text(
                text = gameLabel,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = TrophyGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            if (profile.gun.isNotBlank()) {
              Surface(
                color = NeonCyan.copy(alpha = 0.14f),
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
              ) {
                Text(
                  text = "Gun: ${profile.gun}",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                  color = NeonCyan,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
              }
            }
          }
        }

        // Row C: Description Box (Full text entered in Skill Zone form, no truncation)
        if (profile.description.isNotBlank()) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ElectricIndigo.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
              Text(
                text = "Description",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = ElectricIndigo
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = profile.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
              )
            }
          }
        }

        // Row D: Action Buttons (Admin / Host / Player)
        if (isAdmin) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Button(
              onClick = { onAdminViewCandidates?.invoke() },
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("admin_view_candidates_${profile.id}"),
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = if (acceptedCandidateName != null) SuccessGreen.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (acceptedCandidateName != null) SuccessGreen else MaterialTheme.colorScheme.onSurface
              ),
              border = BorderStroke(
                1.dp,
                if (acceptedCandidateName != null) SuccessGreen.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
              ),
              contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
              Icon(
                imageVector = Icons.Default.Visibility,
                contentDescription = "View Candidates",
                modifier = Modifier.size(16.dp),
                tint = if (acceptedCandidateName != null) SuccessGreen else MaterialTheme.colorScheme.primary
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "Candidates ($candidateCountBadge)",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }

            Button(
              onClick = { onAdminViewResultsAndReports?.invoke() },
              modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .testTag("admin_results_reports_${profile.id}"),
              shape = RoundedCornerShape(10.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = when {
                  hasSubmittedReport -> AlertRed.copy(alpha = 0.18f)
                  hasSubmittedResult -> TrophyGold.copy(alpha = 0.18f)
                  else -> MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = when {
                  hasSubmittedReport -> AlertRed
                  hasSubmittedResult -> TrophyGold
                  else -> MaterialTheme.colorScheme.onSurface
                }
              ),
              border = BorderStroke(
                1.dp,
                when {
                  hasSubmittedReport -> AlertRed.copy(alpha = 0.7f)
                  hasSubmittedResult -> TrophyGold.copy(alpha = 0.7f)
                  else -> MaterialTheme.colorScheme.outlineVariant
                }
              ),
              contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
              val resultIcon = when {
                hasSubmittedReport -> Icons.Default.Flag
                hasSubmittedResult -> Icons.Default.EmojiEvents
                else -> Icons.Default.Assessment
              }
              Icon(
                imageVector = resultIcon,
                contentDescription = "Match Result & Reports",
                modifier = Modifier.size(16.dp),
                tint = when {
                  hasSubmittedReport -> AlertRed
                  hasSubmittedResult -> TrophyGold
                  else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = when {
                  hasSubmittedReport -> "Dispute!"
                  hasSubmittedResult -> "Results Ready"
                  else -> "Match Results"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
              )
            }
          }
        } else if (isHostUser && isOwnRoom) {
          if (isExpired) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = AlertRed.copy(alpha = 0.12f),
              border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.4f)),
              modifier = Modifier.fillMaxWidth()
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = AlertRed,
                    modifier = Modifier.size(15.dp)
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Schedule completed — edit date & time to republish, or delete.",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = AlertRed
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                  if (onEdit != null) {
                    Button(
                      onClick = onEdit,
                      colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                      modifier = Modifier.weight(1f)
                    ) {
                      Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Edit Date & Time", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                  }
                  if (onDelete != null) {
                    OutlinedButton(
                      onClick = onDelete,
                      border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.6f)),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
                      shape = RoundedCornerShape(8.dp),
                      contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                      Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(14.dp))
                      Spacer(modifier = Modifier.width(4.dp))
                      Text("Delete", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }
          }

          Button(
            onClick = { onViewCandidatesClick?.invoke() },
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("host_view_candidates_${profile.id}"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant,
              contentColor = MaterialTheme.colorScheme.onSurface
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            contentPadding = PaddingValues(horizontal = 12.dp)
          ) {
            Icon(
              imageVector = Icons.Default.Groups,
              contentDescription = "View Candidates",
              modifier = Modifier.size(18.dp),
              tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Candidates ($candidateCountBadge)",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        } else if (!isOwnRoom) {
          val isHostViewingInBrowse = isHostUser && !isOwnRoom
          val effectiveEnabled = if (isHostViewingInBrowse || isJoined) true else buttonEnabled
          val effectiveContainerColor = when {
            isHostViewingInBrowse -> MaterialTheme.colorScheme.surfaceVariant
            isJoined -> SuccessGreen
            else -> ElectricIndigo
          }
          val effectiveTextColor = when {
            isHostViewingInBrowse -> MaterialTheme.colorScheme.onSurface
            isJoined -> Color.White
            buttonEnabled -> Color.White
            isRoomLocked -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
          }
          Button(
            onClick = onJoinClick,
            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("join_match_${profile.id}"),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = effectiveContainerColor,
              contentColor = effectiveTextColor,
              disabledContainerColor = if (isRoomLocked) MaterialTheme.colorScheme.error.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant,
              disabledContentColor = if (isRoomLocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            ),
            enabled = effectiveEnabled
          ) {
            val buttonText = when {
              isHostViewingInBrowse -> "MY ROOM"
              isJoined -> "JOINED ✓"
              isCandidateLimitReached -> "ROOM FULL (7/7)"
              else -> "JOIN SKILL ZONE"
            }
            if (isRoomLocked && !isJoined && !isHostViewingInBrowse) {
              Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.error)
              Spacer(modifier = Modifier.width(6.dp))
            } else if (isJoined) {
              Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color.White)
              Spacer(modifier = Modifier.width(6.dp))
            }
            Text(buttonText, fontWeight = FontWeight.Bold, color = effectiveTextColor, style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}
