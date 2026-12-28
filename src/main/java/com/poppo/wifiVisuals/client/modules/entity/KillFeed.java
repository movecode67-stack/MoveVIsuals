package com.poppo.wifiVisuals.client.modules.entity;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class KillFeed {
   private static final Pattern VICTIM_FIRST = Pattern.compile(
      "\\b(zabit[ya]|zgin(al|ela)|umarl[a]?|poleg(l|la)|padl[a]?|przegral[a]?|pokonan[ya]|wyeliminowan[ya]|rozwalon[ya]|zniszczon[ya]|zamordowan[ya]|zostal[a]? \\S+[nt][ya]|(was|were|been|got) \\S+|died|dead|lost|smierc)\\b"
   );
   private static final Pattern KILLER_FIRST = Pattern.compile(
      "\\b(zabil[a]?|zabija|zabojstwo|pokonal[a]?|pokonuje|wyeliminowal[a]?|eliminuje|rozwalil[a]?|zniszczyl[a]?|zamordowal[a]?|zmasakrowal[a]?|dobil[a]?|usmiercil[a]?|zastrzelil[a]?|kill(ed|s)?|slew|slain|murdered|eliminated|defeated|destroyed|executed|smashed|finished|shot)\\b"
   );
   private static final Pattern BY = Pattern.compile("\\b(przez|z rak|z reki|od|z|by|to|against|from)[^a-z0-9_]+(gracza |player )?$");
   private static final Pattern ME_DEAD = Pattern.compile(
      "\\b(zostal[ae]s|zgin(al|ela)[e]?s|umarl[ae]s|przegral[ae]s|cie|ciebie zabi\\S+|you (were|have been|got|died|lost|are dead)|(killed|slain|defeated|murdered|eliminated) you)\\b"
   );
   private static final Pattern ME_KILLER = Pattern.compile(
      "\\b(zabil[ae]s|pokonal[ae]s|wyeliminowal[ae]s|rozwalil[ae]s|zniszczyl[ae]s|zamordowal[ae]s|dobil[ae]s|za zabi\\S+|zabojstwo|zabicie|przez ciebie|you (have )?(killed|slew|slain|murdered|eliminated|defeated|destroyed)|for killing|by you|kill)\\b"
   );
   private static final Pattern VICTIM_LABEL = Pattern.compile("\\b(ofiara|victim)[^a-z0-9_]+$");
   private static final Pattern KILLER_LABEL = Pattern.compile("\\b(zabojca|killer|morderca)[^a-z0-9_]+$");
   private static final String SIGNS = "☠\ud83d\udc80⚔\ud83d\udde1⚰†✝\ud83c\udff9➳☢";
   private static final String ARROWS = "»→➜➔⇒➤>›";
   private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
   private static final String POLISH = "ąćęłńóśźż";
   private static final String PLAIN = "acelnoszz";

   private KillFeed() {
   }

   static KillFeed.Reading read(String text, String me, Collection<String> players) {
      if (text != null && text.length() <= 300 && me != null) {
         String line = fold(text);
         List<KillFeed.Name> names = new ArrayList();
         find(names, line, me);

         for (String p : players) {
            if (!p.equalsIgnoreCase(me)) {
               find(names, line, p);
            }
         }

         if (names.isEmpty()) {
            return KillFeed.Reading.NONE;
         }

         names.sort((a, b) -> a.from != b.from ? Integer.compare(a.from, b.from) : Integer.compare(b.to, a.to));
         List<KillFeed.Name> once = new ArrayList();

         for (KillFeed.Name n : names) {
            if (once.stream().noneMatch(o -> o.nick.equalsIgnoreCase(n.nick))) {
               once.add(n);
            }
         }

         names = once;
         if (!speech(line, (KillFeed.Name)names.get(0))
            && (
               !line.startsWith("[")
                  || !line.substring(0, ((KillFeed.Name)names.get(0)).from).matches(".*(->|[»→➜➔⇒➤>›])\\s*")
                  || !line.startsWith("]", ((KillFeed.Name)names.get(0)).to)
            )) {
            boolean victimFirst = VICTIM_FIRST.matcher(line).find();
            boolean killerFirst = KILLER_FIRST.matcher(line).find();
            if (names.size() == 1) {
               KillFeed.Name only = (KillFeed.Name)names.get(0);
               if (only.nick.equalsIgnoreCase(me) || ME_DEAD.matcher(line).find()) {
                  return KillFeed.Reading.NONE;
               } else if (ME_KILLER.matcher(line).find()) {
                  return new KillFeed.Reading(KillFeed.Verdict.SELF, only.nick);
               } else {
                  String before = line.substring(0, only.from);
                  String after = line.substring(only.to);
                  if (BY.matcher(before).find() || KILLER_LABEL.matcher(before).find()) {
                     return KillFeed.Reading.NONE;
                  } else {
                     return victimFirst
                        ? new KillFeed.Reading(
                           after.matches(".*\\b(przez|by|od|z rak|z reki)\\b.*") ? KillFeed.Verdict.OTHER : KillFeed.Verdict.SELF, only.nick
                        )
                        : KillFeed.Reading.NONE;
                  }
               }
            } else {
               KillFeed.Name killer = null;
               KillFeed.Name victim = null;

               for (KillFeed.Name n : names) {
                  String before = line.substring(0, n.from);
                  if (victim == null && VICTIM_LABEL.matcher(before).find()) {
                     victim = n;
                  } else if (killer == null && KILLER_LABEL.matcher(before).find()) {
                     killer = n;
                  }
               }

               if (killer == null && victim == null && victimFirst) {
                  for (KillFeed.Name n : names.subList(1, names.size())) {
                     if (BY.matcher(line.substring(0, n.from)).find()) {
                        killer = n;
                        break;
                     }
                  }

                  if (killer == null && !killerFirst) {
                     killer = (KillFeed.Name)names.get(1);
                  }

                  if (killer != null) {
                     victim = (KillFeed.Name)names.get(0);
                  }
               }

               if (killer == null && victim == null && (killerFirst || sign(line, names))) {
                  killer = (KillFeed.Name)names.get(0);
                  victim = (KillFeed.Name)names.get(1);
               }

               if (killer == null) {
                  for (KillFeed.Name n : names) {
                     if (victim != null && n != victim) {
                        killer = n;
                        break;
                     }
                  }
               }

               if (victim == null) {
                  for (KillFeed.Name n : names) {
                     if (killer != null && n != killer) {
                        victim = n;
                        break;
                     }
                  }
               }

               return killer != null && victim != null && !victim.nick.equalsIgnoreCase(me)
                  ? new KillFeed.Reading(killer.nick.equalsIgnoreCase(me) ? KillFeed.Verdict.MINE : KillFeed.Verdict.OTHER, victim.nick)
                  : KillFeed.Reading.NONE;
            }
         } else {
            return KillFeed.Reading.NONE;
         }
      } else {
         return KillFeed.Reading.NONE;
      }
   }

   private static void find(List<KillFeed.Name> out, String line, String nick) {
      String wanted = nick.toLowerCase(Locale.ROOT);
      if (wanted.length() >= 3) {
         for (int at = line.indexOf(wanted); at >= 0; at = line.indexOf(wanted, at + 1)) {
            int end = at + wanted.length();
            if ((at == 0 || !word(line.charAt(at - 1))) && (end == line.length() || !word(line.charAt(end)))) {
               out.add(new KillFeed.Name(nick, at, end));
            }
         }
      }
   }

   private static boolean word(char c) {
      return c == '_' || c >= '0' && c <= '9' || c >= 'a' && c <= 'z';
   }

   private static boolean speech(String line, KillFeed.Name first) {
      if (line.matches("(\\s*[\\[(][^\\])]*[\\])])*\\s*<[^<>]{1,40}>\\s.*")) {
         return true;
      }

      int i = first.to;

      while (i < line.length() && " ])}|".indexOf(line.charAt(i)) >= 0) {
         i++;
      }

      if (i >= line.length()) {
         return false;
      }

      char c = line.charAt(i);
      if (c == ':') {
         return true;
      }

      if (c == '>' && first.from > 0 && line.charAt(first.from - 1) == '<') {
         return true;
      }

      boolean arrow = c == '-' && i + 1 < line.length() && line.charAt(i + 1) == '>';
      if (!arrow && "»→➜➔⇒➤>›".indexOf(c) < 0) {
         return false;
      }

      String rest = line.substring(i + (arrow ? 2 : 1)).replaceAll("^[^a-z0-9_]+", "");
      return !KILLER_FIRST.matcher(rest).lookingAt() && !VICTIM_FIRST.matcher(rest).lookingAt() && !rest.matches("[a-z0-9_]+[^a-z]*");
   }

   private static boolean sign(String line, List<KillFeed.Name> names) {
      KillFeed.Name a = (KillFeed.Name)names.get(0);
      KillFeed.Name b = (KillFeed.Name)names.get(1);
      String between = line.substring(a.to, b.from);
      if (between.codePoints().anyMatch(c -> "☠\ud83d\udc80⚔\ud83d\udde1⚰†✝\ud83c\udff9➳☢".indexOf(c) >= 0)) {
         return true;
      }

      String rest = line.substring(0, a.from) + " " + between + " " + line.substring(b.to);
      return (between.contains("->") || between.codePoints().anyMatch(c -> "»→➜➔⇒➤>›".indexOf(c) >= 0)) && !rest.matches(".*[a-z].*");
   }

   static String fold(String text) {
      StringBuilder out = new StringBuilder(text.length());

      for (int i = 0; i < text.length(); i++) {
         char c = text.charAt(i);
         if (c == 167) {
            i++;
         } else {
            c = Character.toLowerCase(c);
            int at = c < 128 ? -1 : "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ".indexOf(c);
            if (at >= 0) {
               c = (char)(97 + at);
            } else if (c >= 128 && (at = "ąćęłńóśźż".indexOf(c)) >= 0) {
               c = "acelnoszz".charAt(at);
            }

            out.append(c);
         }
      }

      return out.toString();
   }

   @Environment(EnvType.CLIENT)
   private record Name(String nick, int from, int to) {
   }

   @Environment(EnvType.CLIENT)
   record Reading(KillFeed.Verdict verdict, String victim) {
      static final KillFeed.Reading NONE = new KillFeed.Reading(KillFeed.Verdict.NOTHING, null);
   }

   @Environment(EnvType.CLIENT)
   enum Verdict {
      MINE,
      SELF,
      OTHER,
      NOTHING;
   }
}
