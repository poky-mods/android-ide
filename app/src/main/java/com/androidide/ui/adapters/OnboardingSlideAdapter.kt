package com.androidide.ui.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.androidide.R
import com.androidide.databinding.FragmentOnboardingSlideBinding

/** Immutable snapshot of the SDK setup card shown on onboarding slide 2. */
data class OnboardingSlideState(
    val setupStatus: String = "",
    val setupPercent: Int = 0,
    val setupRunning: Boolean = false
)

/** ViewPager2 adapter for the four XML onboarding slides. */
class OnboardingSlideAdapter : RecyclerView.Adapter<OnboardingSlideAdapter.ViewHolder>() {

    var state: OnboardingSlideState = OnboardingSlideState()
        set(value) {
            field = value
            notifyItemChanged(SETUP_PAGE)
        }

    override fun getItemCount(): Int = TITLES.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = FragmentOnboardingSlideBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(position, state)
    }

    class ViewHolder(private val binding: FragmentOnboardingSlideBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(position: Int, state: OnboardingSlideState) {
            binding.slideTitle.setText(TITLES[position])
            binding.slideBody.setText(BODIES[position])
            binding.slideIcon.visibility = if (position == 0) View.VISIBLE else View.GONE
            binding.slideSetupCard.visibility = if (position == SETUP_PAGE) View.VISIBLE else View.GONE
            if (position == SETUP_PAGE) {
                binding.slideSetupStatus.text = state.setupStatus
                val showProgress = state.setupRunning
                binding.slideSetupProgress.visibility =
                    if (showProgress) View.VISIBLE else View.GONE
                binding.slideSetupPercent.visibility =
                    if (showProgress && state.setupPercent > 0) View.VISIBLE else View.GONE
                if (showProgress) {
                    binding.slideSetupProgress.progress = state.setupPercent.coerceIn(0, 100)
                    binding.slideSetupPercent.text = "${state.setupPercent}%"
                }
            }
        }
    }

    private companion object {
        const val SETUP_PAGE = 2
        val TITLES = intArrayOf(
            R.string.onboarding_welcome_title,
            R.string.onboarding_permissions_title,
            R.string.onboarding_setup_title,
            R.string.onboarding_finish_title
        )
        val BODIES = intArrayOf(
            R.string.onboarding_welcome_body,
            R.string.onboarding_permissions_body,
            R.string.onboarding_setup_body,
            R.string.onboarding_finish_body
        )
    }
}
